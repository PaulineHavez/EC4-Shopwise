"""
Shared fixtures for the behavioural tests of the recommendation models
(CheckList: MFT / INV / DIR – Ribeiro et al., ACL 2020).

The tests run on a small, hand-made catalogue whose expected answers are known.
Every row is complete: products have id, name, description, price, status and univers;
orders have id, customer_id and date; order lines have id, order_id, product_id and quantity.
Data always goes through preprocessing.clean(), exactly like load_data() does in production.
"""
import os
import sys

import pandas as pd
import pytest

RECO_DIR = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, RECO_DIR)

from data_loader import load_data  # noqa: E402
from preprocessing import clean  # noqa: E402
from recommandation.best_sellers import BestSellers  # noqa: E402
from recommandation.item_based import ItemBased  # noqa: E402

# ---------------------------------------------------------------------------
# Hand-made catalogue
# ---------------------------------------------------------------------------
# id: (name, price, status, univers)
PRODUCTS = {
    1: ("Chaussures running", 111.90, "disponible", "running"),
    2: ("Chaussettes techniques", 12.33, "disponible", "running"),
    3: ("Gourde souple", 19.90, "disponible", "running"),
    4: ("Lampe frontale", 34.50, "disponible", "running"),
    5: ("Clavier mécanique", 89.00, "disponible", "gaming"),
    6: ("Souris gamer", 49.99, "disponible", "gaming"),
    7: ("Casque audio", 79.00, "disponible", "gaming"),
    8: ("Tapis de souris", 14.90, "disponible", "gaming"),
    9: ("Manette sans fil", 59.90, "indisponible", "gaming"),
    10: ("Lampe de bureau", 29.90, "disponible", "bureau"),  # never sold
}

RUNNING = {1, 2, 3, 4}
GAMING = {5, 6, 7, 8, 9}
UNAVAILABLE = 9
NEVER_SOLD = 10

# (basket of product ids, number of orders with that basket)
# Counts are chosen so that no two products tie, in sales or in similarity.
# Orders per product: 1:10  5:9  2:7  6:6  3:5  7:4  4:2  9:2 (unavailable)  8:1  10:0
BASKETS = [
    ([1, 2], 6),
    ([1, 3], 4),
    ([2, 3], 1),
    ([4], 2),
    ([5, 6], 5),
    ([5, 7], 2),
    ([5, 9], 2),
    ([6, 8], 1),
    ([7], 2),
]

# Expected ranking of available products by number of orders
BEST_SELLERS = [1, 5, 2, 6, 3, 7, 4, 8]


def make_raw(baskets=BASKETS, products=PRODUCTS, quantities=None):
    """
    Build complete raw tables (as read from the CSV files).
    quantities: optional {(order_index, product_id): quantity}, 1 by default.
    """
    quantities = quantities or {}
    products_df = pd.DataFrame([
        {"id": pid, "name": name, "description": f"{name} – univers {univers}.",
         "price": price, "status": status, "univers": univers}
        for pid, (name, price, status, univers) in products.items()
    ])

    orders, lines = [], []
    order_id = 0
    for basket, count in baskets:
        for _ in range(count):
            order_id += 1
            orders.append({"id": order_id, "customer_id": 100 + order_id % 7,
                           "date": f"2025-03-{1 + order_id % 28:02d} 10:00:00"})
            for pid in basket:
                lines.append({"id": len(lines) + 1, "order_id": order_id, "product_id": pid,
                              "quantity": quantities.get((order_id, pid), 1)})

    return {"products": products_df, "orders": pd.DataFrame(orders), "order_lines": pd.DataFrame(lines)}


def prepare(raw):
    """Same cleaning as load_data()."""
    cleaned, _ = clean(raw)
    return cleaned


# Every model variant under test: (id, factory)
MODELS = {
    "bestsellers-quantity": lambda: BestSellers(by="quantity"),
    "bestsellers-orders": lambda: BestSellers(by="orders"),
    "itembased-cosine": lambda: ItemBased(method="cosine"),
    "itembased-knn": lambda: ItemBased(method="knn"),
}
ITEM_BASED = ["itembased-cosine", "itembased-knn"]


def fit(model_name, raw):
    return MODELS[model_name]().fit(prepare(raw))


def ranking(model, product_id=None):
    """Full list of recommendations (every product that can be recommended)."""
    return [int(p) for p in model.recommend(product_id, k=len(PRODUCTS))]


@pytest.fixture(params=list(MODELS))
def model_name(request):
    return request.param


@pytest.fixture(params=ITEM_BASED)
def item_based_name(request):
    return request.param


@pytest.fixture
def raw():
    return make_raw()


@pytest.fixture(scope="session")
def real_data():
    return load_data(os.path.join(RECO_DIR, "data"))
