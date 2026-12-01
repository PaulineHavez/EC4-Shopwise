"""
DIR – Directional Expectation Tests.
A relevant change must move the output in the expected direction.
"""
import pytest

from conftest import BASKETS, BEST_SELLERS, PRODUCTS, fit, make_raw, ranking

VIEWED = [None] + list(PRODUCTS)


def rank(recos, pid):
    """Position of pid in the list (0 = first); after the end when absent."""
    return recos.index(pid) if pid in recos else len(PRODUCTS)


# ---------------------------------------------------------------------------
# Availability
# ---------------------------------------------------------------------------
def test_product_made_unavailable_disappears_and_others_move_up(model_name, raw):
    catalogue = dict(PRODUCTS)
    name, price, _, univers = catalogue[2]
    catalogue[2] = (name, price, "indisponible", univers)

    before, after = fit(model_name, raw), fit(model_name, make_raw(products=catalogue))
    for viewed in VIEWED:
        old, new = ranking(before, viewed), ranking(after, viewed)
        assert 2 not in new, f"viewed product {viewed}"
        for pid in new:
            assert rank(new, pid) <= rank(old, pid), f"{pid} went down on page {viewed}"


def test_product_made_available_can_be_recommended(model_name, raw):
    catalogue = dict(PRODUCTS)
    name, price, _, univers = catalogue[9]
    catalogue[9] = (name, price, "disponible", univers)

    model = fit(model_name, make_raw(products=catalogue))
    assert 9 in ranking(model)


# ---------------------------------------------------------------------------
# Sales volume (BestSellers)
# ---------------------------------------------------------------------------
@pytest.mark.parametrize("by", ["quantity", "orders"])
@pytest.mark.parametrize("product", [3, 4, 7, 8])
def test_more_sales_never_lower_the_rank(by, product, raw):
    more_sales = make_raw(baskets=BASKETS + [([product], 3)])
    before, after = fit(f"bestsellers-{by}", raw), fit(f"bestsellers-{by}", more_sales)
    assert rank(ranking(after), product) <= rank(ranking(before), product)


@pytest.mark.parametrize("by", ["quantity", "orders"])
def test_many_more_sales_make_the_product_the_best_seller(by, raw):
    # 8 is the least sold product (1 order); 10 more orders make it the most sold (11 > 10)
    more_sales = make_raw(baskets=BASKETS + [([8], 10)])
    assert ranking(fit(f"bestsellers-{by}", more_sales))[0] == 8


def test_larger_quantity_moves_product_up_when_ranking_by_quantity(raw):
    # The last order (id 25) contains only product 7: 20 units instead of 1
    # -> 23 units in total for 7, more than product 1 (10 units)
    last_order = sum(count for _, count in BASKETS)
    bulk = make_raw(quantities={(last_order, 7): 20})
    assert ranking(fit("bestsellers-quantity", raw)) == BEST_SELLERS
    assert ranking(fit("bestsellers-quantity", bulk))[0] == 7


# ---------------------------------------------------------------------------
# Co-purchases (ItemBased)
# ---------------------------------------------------------------------------
def test_new_co_purchases_bring_products_closer(item_based_name, raw):
    # 1 and 4 were never bought together; 5 new orders contain both
    together = make_raw(baskets=BASKETS + [([1, 4], 5)])
    before, after = fit(item_based_name, raw), fit(item_based_name, together)

    assert rank(ranking(after, 1), 4) < rank(ranking(before, 1), 4)
    assert rank(ranking(after, 4), 1) <= rank(ranking(before, 4), 1)
    assert after.recommend(4, k=1) == [1]


def test_cross_universe_co_purchases_enter_the_recommendations(item_based_name, raw):
    # Customers start buying running shoes (1) with a mouse pad (8)
    together = make_raw(baskets=BASKETS + [([1, 8], 8)])
    before, after = fit(item_based_name, raw), fit(item_based_name, together)

    assert rank(ranking(after, 1), 8) < rank(ranking(before, 1), 8)
    assert 8 in after.recommend(1, k=3)


def test_stronger_co_purchase_overtakes_weaker_one(item_based_name, raw):
    # Today 1 -> [2, 3]. Many more orders of 1 with 3 make 3 the closest product
    more_with_3 = make_raw(baskets=BASKETS + [([1, 3], 10)])
    assert fit(item_based_name, raw).recommend(1, k=2) == [2, 3]
    assert fit(item_based_name, more_with_3).recommend(1, k=2) == [3, 2]


def test_buying_products_separately_moves_them_apart(item_based_name, raw):
    # 2 bought alone many times: it becomes less similar to 1 than 3 is
    alone = make_raw(baskets=BASKETS + [([2], 30)])
    before, after = fit(item_based_name, raw), fit(item_based_name, alone)
    assert rank(ranking(after, 1), 2) > rank(ranking(before, 1), 2)
