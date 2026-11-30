"""
Quick manual test of a recommendation model.

Usage:
    python try_model.py                 # a few example products, k=5
    python try_model.py 12              # recommendations for product 12
    python try_model.py 12 --k 3
    python try_model.py 12 --model item   # item-based model
"""
import argparse

from data_loader import load_data
from recommandation.best_sellers import BestSellers
from recommandation.item_based import ItemBased

MODELS = {
    "bestsellers": lambda: BestSellers(by="orders"),
    "item": lambda: ItemBased(method="cosine"),
}


def show(model, products, product_id, k):
    names = products.set_index("id")["name"]
    status = products.set_index("id")["status"]
    universe = products.set_index("id")["univers"]  # hidden truth, to eyeball results

    viewed = (f"{product_id} - {names[product_id]} ({universe[product_id]})"
              if product_id is not None else "aucun")
    print(f"\nProduit consulté : {viewed}")

    recos = model.recommend(product_id, k=k)
    for rank, pid in enumerate(recos, 1):
        print(f"  {rank}. [{pid:>2}] {names[pid]:<28} ({status[pid]}, {universe[pid]})")

    # Sanity checks on the output
    assert len(recos) == k, "wrong number of recommendations"
    assert product_id not in recos, "viewed product was recommended"
    assert all(status[pid] == "disponible" for pid in recos), "unavailable product recommended"


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("product_id", type=int, nargs="?", help="id of the viewed product")
    parser.add_argument("--k", type=int, default=5, help="number of recommendations")
    parser.add_argument("--model", choices=MODELS, default="bestsellers", help="model to test")
    args = parser.parse_args()

    data = load_data()
    products = data["products"]
    model = MODELS[args.model]().fit(data)
    print(f"Modèle : {type(model).__name__}")

    if args.product_id is not None:
        if args.product_id not in set(products["id"]):
            parser.error(f"product_id {args.product_id} inconnu")
        show(model, products, args.product_id, args.k)
    else:
        # No product, the best seller itself, and an unavailable product
        unavailable = products.loc[products["status"] == "indisponible", "id"].iloc[0]
        best_seller = BestSellers(by="orders").fit(data).ranking[0]
        for pid in [None, best_seller, int(unavailable)]:
            show(model, products, pid, args.k)

    print("\nOK : tous les contrôles sont passés.")


if __name__ == "__main__":
    main()
