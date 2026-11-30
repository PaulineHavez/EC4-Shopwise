"""
Offline evaluation of the recommendation models on held-out orders.

Protocol:
1. Temporal split: the most recent orders (test_ratio) are kept aside as test
   data. Models are trained on the products catalogue + the older orders only.
2. Leave-one-out on each test order with >= 2 products: every product of the
   order is in turn used as the "viewed" product, the other products of the
   same order are the targets the model should find.
3. Metrics averaged over all queries: hit rate@k, precision@k, recall@k.

Usage:
    python evaluate.py
    python evaluate.py --k 10 --test-ratio 0.3
"""
import argparse

import pandas as pd

from data_loader import load_data
from recommandation.best_sellers import BestSellers
from recommandation.item_based import ItemBased

MODELS = {
    "BestSellers": lambda: BestSellers(by="orders"),
    "ItemBased": lambda: ItemBased(method="cosine"),
}


def temporal_split(data, test_ratio=0.2):
    """Split orders by date: the last test_ratio of orders go to the test set.

    The products catalogue is shared: it is known in advance, it's not
    something the model has to predict.
    """
    orders = data["orders"]
    lines = data["order_lines"]

    cutoff = orders["date"].quantile(1 - test_ratio)
    # Orders without a date can't be placed in time: keep them in train
    is_test = orders["date"] > cutoff
    test_ids = orders.loc[is_test, "id"]

    line_is_test = lines["order_id"].isin(test_ids)
    train = {"products": data["products"],
             "orders": orders[~is_test],
             "order_lines": lines[~line_is_test]}
    test = {"products": data["products"],
            "orders": orders[is_test],
            "order_lines": lines[line_is_test]}
    return train, test, cutoff


def build_queries(test):
    """Leave-one-out queries: (viewed product, set of products to find)."""
    products = test["products"]
    available = set(products.loc[products["status"] == "disponible", "id"])

    queries = []
    for _, basket in test["order_lines"].groupby("order_id")["product_id"]:
        basket = set(basket)
        if len(basket) < 2:
            continue  # nothing to predict from a single product
        for viewed in basket:
            # Unavailable products can never be recommended (business rule),
            # so they are not counted as targets
            targets = (basket - {viewed}) & available
            if targets:
                queries.append((viewed, targets))
    return queries


def evaluate(model, queries, k=5):
    hits, precisions, recalls = [], [], []
    for viewed, targets in queries:
        recos = set(model.recommend(viewed, k=k))
        found = len(recos & targets)
        hits.append(found > 0)
        precisions.append(found / k)
        recalls.append(found / len(targets))
    n = len(queries)
    return {f"hit_rate@{k}": sum(hits) / n,
            f"precision@{k}": sum(precisions) / n,
            f"recall@{k}": sum(recalls) / n}


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--k", type=int, default=5, help="number of recommendations")
    parser.add_argument("--test-ratio", type=float, default=0.2, help="share of orders held out")
    args = parser.parse_args()

    data = load_data()
    train, test, cutoff = temporal_split(data, args.test_ratio)
    queries = build_queries(test)

    print(f"Découpage au {cutoff:%Y-%m-%d %H:%M}")
    print(f"  train : {len(train['orders']):>6} commandes, {len(train['order_lines']):>6} lignes")
    print(f"  test  : {len(test['orders']):>6} commandes, {len(test['order_lines']):>6} lignes")
    print(f"  requêtes de test (leave-one-out) : {len(queries)}\n")

    results = {}
    for name, make in MODELS.items():
        model = make().fit(train)  # trained on train data ONLY
        results[name] = evaluate(model, queries, k=args.k)

    print(pd.DataFrame(results).T.to_string(float_format=lambda x: f"{x:.1%}"))


if __name__ == "__main__":
    main()
