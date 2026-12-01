"""
INV – Invariance Tests.
A change that is not relevant to the recommendation must not change the output.
Each test compares the full recommendation list of every page before and after the change.
"""
import pandas as pd
import pytest

from conftest import BASKETS, PRODUCTS, UNAVAILABLE, fit, make_raw, ranking

VIEWED = [None] + list(PRODUCTS)


def assert_same_recommendations(model_name, before, after, viewed=VIEWED):
    model_before, model_after = fit(model_name, before), fit(model_name, after)
    for pid in viewed:
        assert ranking(model_after, pid) == ranking(model_before, pid), f"viewed product {pid}"


# ---------------------------------------------------------------------------
# Presentation of the data
# ---------------------------------------------------------------------------
def test_row_order_does_not_matter(model_name, raw):
    shuffled = {name: df.sample(frac=1, random_state=42) for name, df in raw.items()}
    assert_same_recommendations(model_name, raw, shuffled)


def test_order_and_line_ids_do_not_matter(model_name, raw):
    renumbered = {name: df.copy() for name, df in raw.items()}
    renumbered["orders"]["id"] += 5000
    renumbered["order_lines"]["order_id"] += 5000
    renumbered["order_lines"]["id"] += 9000
    assert_same_recommendations(model_name, raw, renumbered)


def test_status_case_and_spaces_do_not_matter(model_name, raw):
    messy = {name: df.copy() for name, df in raw.items()}
    messy["products"]["status"] = messy["products"]["status"].map(lambda s: f"  {s.upper()} ")
    assert_same_recommendations(model_name, raw, messy)


# ---------------------------------------------------------------------------
# Attributes the models do not use
# ---------------------------------------------------------------------------
def test_product_name_description_and_price_do_not_matter(model_name, raw):
    changed = {name: df.copy() for name, df in raw.items()}
    products = changed["products"]
    products["name"] = products["name"] + " (nouvelle collection)"
    products["description"] = "Description réécrite par le marketing."
    products["price"] = products["price"] * 1.2
    assert_same_recommendations(model_name, raw, changed)


def test_customer_and_date_of_orders_do_not_matter(model_name, raw):
    changed = {name: df.copy() for name, df in raw.items()}
    changed["orders"]["customer_id"] = 1
    changed["orders"]["date"] = "2024-12-24 18:00:00"
    assert_same_recommendations(model_name, raw, changed)


@pytest.mark.parametrize("insensitive_model", ["bestsellers-orders", "itembased-cosine", "itembased-knn"])
def test_quantities_do_not_matter_for_order_based_models(insensitive_model, raw):
    # These models count orders, not units: buying 5 units is the same as buying 1
    changed = {name: df.copy() for name, df in raw.items()}
    changed["order_lines"]["quantity"] = 5
    assert_same_recommendations(insensitive_model, raw, changed)


# ---------------------------------------------------------------------------
# Data that cleaning removes, or that cannot be recommended
# ---------------------------------------------------------------------------
def test_exact_duplicate_lines_do_not_matter(model_name, raw):
    duplicated = {name: df.copy() for name, df in raw.items()}
    duplicated["order_lines"] = pd.concat([raw["order_lines"], raw["order_lines"].head(10)])
    assert_same_recommendations(model_name, raw, duplicated)


def test_invalid_lines_do_not_matter(model_name, raw):
    polluted = {name: df.copy() for name, df in raw.items()}
    next_id = int(raw["order_lines"]["id"].max()) + 1
    invalid = pd.DataFrame([
        {"id": next_id, "order_id": 1, "product_id": 5, "quantity": 0},         # quantity <= 0
        {"id": next_id + 1, "order_id": 1, "product_id": 999, "quantity": 1},   # unknown product
        {"id": next_id + 2, "order_id": 9999, "product_id": 5, "quantity": 1},  # unknown order
    ])
    polluted["order_lines"] = pd.concat([raw["order_lines"], invalid])
    assert_same_recommendations(model_name, raw, polluted)


def test_new_product_never_sold_does_not_matter(model_name, raw):
    catalogue = dict(PRODUCTS)
    catalogue[11] = ("Tapis de yoga", 24.90, "disponible", "running")
    assert_same_recommendations(model_name, raw, make_raw(products=catalogue))


def test_sales_of_an_unavailable_product_alone_do_not_matter(model_name, raw):
    # Orders that only contain the unavailable product 9
    with_extra_sales = make_raw(baskets=BASKETS + [([UNAVAILABLE], 5)])
    viewed = [p for p in VIEWED if p != UNAVAILABLE]
    assert_same_recommendations(model_name, raw, with_extra_sales, viewed)
