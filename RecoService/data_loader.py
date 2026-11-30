import os
from abc import ABC, abstractmethod

import pandas as pd

from preprocessing import clean


def load_raw_data(data_dir="data"):
    """Read the CSV files as they are, without any cleaning."""
    products = pd.read_csv(os.path.join(data_dir, "products.csv"))
    orders = pd.read_csv(os.path.join(data_dir, "orders.csv"))
    order_lines = pd.read_csv(os.path.join(data_dir, "order_lines.csv"))
    return {"products": products, "orders": orders, "order_lines": order_lines}


def load_data(data_dir="data", verbose=False):
    """Single entry point for the models: read + clean the data."""
    cleaned, log = clean(load_raw_data(data_dir))
    if verbose:
        print("\n".join(log) if log else "Aucun problème détecté.")
    return cleaned


class Recommender(ABC):

    @abstractmethod
    def fit(self, data):
        """Learn from the data (dictionary of DataFrames)."""

    @abstractmethod
    def recommend(self, product_id, k=5):
        """Return a list of k recommended product_ids."""
