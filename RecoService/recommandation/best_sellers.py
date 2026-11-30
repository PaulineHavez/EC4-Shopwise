"""
Baseline model: recommend the best-selling available products,
whatever the product being viewed.
"""
from data_loader import Recommender, load_data


class BestSellers(Recommender):

    def __init__(self, by="quantity"):
        """
        by = "quantity": sum of quantities sold (units)
        by = "orders":   number of distinct orders containing the product
        """
        if by not in ("quantity", "orders"):
            raise ValueError("by must be 'quantity' or 'orders'")
        self.by = by
        self.ranking = []

    def fit(self, data):
        products = data["products"]
        lines = data["order_lines"]

        # Available products only
        available_ids = products.loc[products["status"] == "disponible", "id"]

        # Sales per product, highest first
        grouped = lines.groupby("product_id")
        if self.by == "quantity":
            sales = grouped["quantity"].sum()
        else:
            sales = grouped["order_id"].nunique()
        sales = sales.sort_values(ascending=False)

        # Keep only available products in the ranking
        sales = sales[sales.index.isin(available_ids)]
        self.ranking = sales.index.tolist()
        return self

    def recommend(self, product_id=None, k=5):
        # The viewed product itself is never recommended
        return [pid for pid in self.ranking if pid != product_id][:k]


if __name__ == "__main__":
    # Compare the two ranking variants
    data = load_data()
    by_qty = BestSellers(by="quantity").fit(data)
    by_orders = BestSellers(by="orders").fit(data)

    names = data["products"].set_index("id")["name"]
    top = 10
    print(f"{'rank':<5}{'by quantity':<30}{'by orders':<30}")
    for i, (a, b) in enumerate(zip(by_qty.ranking[:top], by_orders.ranking[:top]), 1):
        print(f"{i:<5}{names[a]:<30}{names[b]:<30}")

    common = set(by_qty.ranking[:top]) & set(by_orders.ranking[:top])
    print(f"\nTop {top} in common: {len(common)}/{top}")
    print("Same full order:", by_qty.ranking == by_orders.ranking)

    print("\nrecommend(product_id=None):", by_qty.recommend())
    print(f"recommend(product_id={by_qty.ranking[0]}):", by_qty.recommend(by_qty.ranking[0]))
