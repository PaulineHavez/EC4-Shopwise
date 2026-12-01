"""
MFT – Minimum Functionality Tests.
Simple cases with a known answer that every model must get right.
"""
import numpy as np
import pytest

from conftest import (BEST_SELLERS, NEVER_SOLD, PRODUCTS, RUNNING, UNAVAILABLE,
                      fit, ranking)
from recommandation.best_sellers import BestSellers
from recommandation.item_based import ItemBased

VIEWED = [None] + list(PRODUCTS)  # home page + every product page


# ---------------------------------------------------------------------------
# Contract shared by every model
# ---------------------------------------------------------------------------
@pytest.mark.parametrize("k", [1, 3, 5])
@pytest.mark.parametrize("viewed", VIEWED)
def test_returns_exactly_k_products(model_name, raw, viewed, k):
    model = fit(model_name, raw)
    assert len(model.recommend(viewed, k=k)) == k


@pytest.mark.parametrize("viewed", VIEWED)
def test_never_recommends_the_viewed_product(model_name, raw, viewed):
    model = fit(model_name, raw)
    assert viewed not in ranking(model, viewed)


@pytest.mark.parametrize("viewed", VIEWED)
def test_never_recommends_an_unavailable_product(model_name, raw, viewed):
    model = fit(model_name, raw)
    assert UNAVAILABLE not in ranking(model, viewed)


@pytest.mark.parametrize("viewed", VIEWED)
def test_recommends_known_products_without_duplicates(model_name, raw, viewed):
    recos = ranking(fit(model_name, raw), viewed)
    assert len(recos) == len(set(recos))
    assert set(recos) <= set(PRODUCTS)


def test_asking_more_than_available_returns_every_candidate(model_name, raw):
    recos = fit(model_name, raw).recommend(1, k=50)
    # every available product that was sold, except the viewed one
    assert sorted(int(p) for p in recos) == sorted(set(BEST_SELLERS) - {1})


@pytest.mark.parametrize("viewed", [None, 1, 5])
def test_smaller_k_is_a_prefix_of_larger_k(model_name, raw, viewed):
    model = fit(model_name, raw)
    assert model.recommend(viewed, k=3) == model.recommend(viewed, k=6)[:3]


# ---------------------------------------------------------------------------
# BestSellers
# ---------------------------------------------------------------------------
@pytest.mark.parametrize("by", ["quantity", "orders"])
def test_bestsellers_ranks_most_sold_products_first(raw, by):
    assert ranking(fit(f"bestsellers-{by}", raw)) == BEST_SELLERS


@pytest.mark.parametrize("by", ["quantity", "orders"])
def test_bestsellers_is_the_same_on_every_product_page(raw, by):
    model = fit(f"bestsellers-{by}", raw)
    assert ranking(model, 6) == [p for p in BEST_SELLERS if p != 6]


def test_bestsellers_rejects_unknown_criterion():
    with pytest.raises(ValueError):
        BestSellers(by="price")


# ---------------------------------------------------------------------------
# ItemBased
# ---------------------------------------------------------------------------
def test_itembased_recommends_most_co_purchased_first(item_based_name, raw):
    model = fit(item_based_name, raw)
    # 1 is bought with 2 (6 orders) more than with 3 (4 orders)
    assert model.recommend(1, k=2) == [2, 3]
    # 5 is bought with 6, then 7 (9 is co-purchased but unavailable)
    assert model.recommend(5, k=2) == [6, 7]


@pytest.mark.parametrize("viewed", [None, NEVER_SOLD, 999])
def test_itembased_falls_back_to_bestsellers_for_unknown_product(item_based_name, raw, viewed):
    model = fit(item_based_name, raw)
    expected = [p for p in BEST_SELLERS if p != viewed][:5]
    assert [int(p) for p in model.recommend(viewed, k=5)] == expected


def test_itembased_completes_with_bestsellers_when_few_co_purchases(item_based_name, raw):
    # 1 has only two co-purchased products (2, 3): the rest comes from the best sellers
    assert ranking(fit(item_based_name, raw), 1)[:4] == [2, 3, 5, 6]


def test_itembased_cosine_and_knn_give_the_same_answer(raw):
    cosine, knn = fit("itembased-cosine", raw), fit("itembased-knn", raw)
    for viewed in VIEWED:
        assert ranking(cosine, viewed) == ranking(knn, viewed)


def test_itembased_rejects_unknown_method():
    with pytest.raises(ValueError):
        ItemBased(method="svd")


# ---------------------------------------------------------------------------
# Real data (data/*.csv): the hidden "univers" column is the ground truth
# ---------------------------------------------------------------------------
def _same_universe_rate(model, data):
    universe = data["products"].set_index("id")["univers"]
    return np.mean([universe[r] == universe[pid]
                    for pid in data["products"]["id"]
                    for r in model.recommend(pid, k=5)])


@pytest.mark.parametrize("method", ["cosine", "knn"])
def test_itembased_stays_in_the_viewed_product_universe_on_real_data(real_data, method):
    model = ItemBased(method=method).fit(real_data)
    assert _same_universe_rate(model, real_data) >= 0.9


def test_itembased_is_more_relevant_than_bestsellers_on_real_data(real_data):
    item_based = ItemBased(method="cosine").fit(real_data)
    best_sellers = BestSellers(by="orders").fit(real_data)
    assert _same_universe_rate(item_based, real_data) > _same_universe_rate(best_sellers, real_data)


def test_running_product_gets_running_recommendations(item_based_name, raw):
    model = fit(item_based_name, raw)
    for viewed in [1, 2, 3]:
        assert set(model.recommend(viewed, k=2)) <= RUNNING
