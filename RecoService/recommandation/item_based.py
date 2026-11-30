"""
Item-based collaborative filtering: "customers who bought this product
also bought...".

Two products are close if they often appear in the same orders.
Each product is a vector over orders (1 if the product is in the order),
and the closeness of two products is the cosine of their vectors.
"""
import numpy as np
import pandas as pd
from scipy.sparse import csr_matrix
from sklearn.metrics.pairwise import cosine_similarity
from sklearn.neighbors import NearestNeighbors

from data_loader import Recommender, load_data
from recommandation.best_sellers import BestSellers


class ItemBased(Recommender):

    def __init__(self, method="cosine"):
        """
        method = "cosine": full products x products similarity matrix
                           (simple, fine for a few thousand products)
        method = "knn":    NearestNeighbors, computes neighbours on demand
                           (alternative for very large catalogues)
        """
        if method not in ("cosine", "knn"):
            raise ValueError("method must be 'cosine' or 'knn'")
        self.method = method

    def fit(self, data):
        products = data["products"]
        lines = data["order_lines"]

        # Map ids to matrix indices: product_ids[i] is the product of row i
        product_idx, self.product_ids = pd.factorize(lines["product_id"])
        order_idx, order_ids = pd.factorize(lines["order_id"])
        self.index_of = {pid: i for i, pid in enumerate(self.product_ids)}

        # Products x orders matrix: 1 if the product is in the order.
        # Binary on purpose: buying 3 units doesn't make two products more alike.
        values = np.ones(len(lines), dtype=np.float32)
        self.matrix = csr_matrix(
            (values, (product_idx, order_idx)),
            shape=(len(self.product_ids), len(order_ids)),
        )
        self.matrix.data[:] = 1  # duplicates (product, order) are summed: cap at 1

        if self.method == "cosine":
            self.similarity = cosine_similarity(self.matrix)  # dense products x products
        else:
            self.knn = NearestNeighbors(metric="cosine", algorithm="brute").fit(self.matrix)

        # Only available products can be recommended
        available = set(products.loc[products["status"] == "disponible", "id"])
        self.available = np.array([pid in available for pid in self.product_ids])

        # Fallback when the product is unknown (never sold, or None)
        self.fallback = BestSellers(by="orders").fit(data)
        return self

    def _scores(self, i):
        """Similarity of product i with every product (row of the matrix)."""
        if self.method == "cosine":
            return self.similarity[i]
        # knn returns distances = 1 - cosine, for all products
        dist, idx = self.knn.kneighbors(self.matrix[i], n_neighbors=len(self.product_ids))
        scores = np.zeros(len(self.product_ids))
        scores[idx[0]] = 1 - dist[0]
        return scores

    def recommend(self, product_id=None, k=5):
        if product_id not in self.index_of:
            return self.fallback.recommend(product_id, k)

        i = self.index_of[product_id]
        scores = self._scores(i).copy()
        scores[i] = -np.inf               # never the product itself
        scores[~self.available] = -np.inf  # never an unavailable product

        best = np.argsort(-scores)[:k]
        recos = [int(self.product_ids[j]) for j in best if scores[j] > 0]

        # Not enough co-purchased products: complete with best sellers
        if len(recos) < k:
            extra = [p for p in self.fallback.recommend(product_id, k + len(recos))
                     if p not in recos]
            recos += extra[: k - len(recos)]
        return recos


if __name__ == "__main__":
    # Sanity check with the hidden truth: recommendations should mostly
    # belong to the same universe as the viewed product.
    data = load_data()
    universe = data["products"].set_index("id")["univers"]

    for method in ("cosine", "knn"):
        model = ItemBased(method=method).fit(data)
        same = [universe[r] == universe[pid]
                for pid in data["products"]["id"]
                for r in model.recommend(pid, k=5)]
        print(f"{method:<7} same universe as viewed product: {np.mean(same):.1%}")

    baseline = BestSellers(by="orders").fit(data)
    same = [universe[r] == universe[pid]
            for pid in data["products"]["id"]
            for r in baseline.recommend(pid, k=5)]
    print(f"{'BestSellers':<7} same universe as viewed product: {np.mean(same):.1%}")
