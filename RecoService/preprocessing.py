"""
Data checks and cleaning, done in one single place right after loading,
so that every model sees exactly the same data.

Called by data_loader.load_data(), which is what the models should use.

Usage:
    python preprocessing.py             # prints the audit + cleaning log
"""
import pandas as pd

VALID_STATUSES = {"disponible", "indisponible"}


# ---------------------------------------------------------------------------
# 1. Audit: look at the data, change nothing
# ---------------------------------------------------------------------------
def audit(data):
    """Print the quality checks for each table and across tables."""
    for name, df in data.items():
        print(f"\n===== {name} =====")
        df.info()
        print("\nMissing values:\n", df.isna().sum().to_string())
        print("Duplicated rows:", df.duplicated().sum())
        print("Duplicated ids :", df["id"].duplicated().sum())
        print(df.describe().to_string())

    products, orders, lines = data["products"], data["orders"], data["order_lines"]
    print("\n===== consistency =====")
    print("status values:", products["status"].unique())
    print("prices <= 0:", (pd.to_numeric(products["price"], errors="coerce") <= 0).sum())
    print("quantities <= 0:", (pd.to_numeric(lines["quantity"], errors="coerce") <= 0).sum())
    print("order_lines with unknown product_id:", (~lines["product_id"].isin(products["id"])).sum())
    print("order_lines with unknown order_id:", (~lines["order_id"].isin(orders["id"])).sum())


# ---------------------------------------------------------------------------
# 2. Cleaning: one decision per problem, each one logged
# ---------------------------------------------------------------------------
def _drop(df, mask, reason, log):
    """Drop the rows where mask is True and log how many were removed."""
    n = int(mask.sum())
    if n:
        log.append(f"{reason}: {n} ligne(s) supprimée(s)")
    return df[~mask]


def clean_products(products, log):
    df = _drop(products, products.duplicated(), "products - lignes en double", log)
    # Same id twice -> keep the first one (an id must be unique)
    df = _drop(df, df["id"].duplicated(), "products - id en double", log)

    # Price must be a number > 0, otherwise the product is unusable -> drop
    df = df.assign(price=pd.to_numeric(df["price"], errors="coerce"))
    df = _drop(df, df["price"].isna() | (df["price"] <= 0), "products - prix manquant ou <= 0", log)

    # No name -> drop (can't be displayed); no description -> keep with empty text
    df = _drop(df, df["name"].isna(), "products - nom manquant", log)
    n_desc = int(df["description"].isna().sum())
    if n_desc:
        log.append(f"products - description manquante: {n_desc} remplacée(s) par ''")
    df = df.assign(description=df["description"].fillna(""))

    # Status: normalise case/spaces; anything unknown is treated as
    # "indisponible" (safer: we never recommend a product we're unsure about)
    status = df["status"].astype(str).str.strip().str.lower()
    unknown = ~status.isin(VALID_STATUSES)
    if unknown.any():
        log.append(f"products - status inconnu {sorted(status[unknown].unique())}: "
                   f"{int(unknown.sum())} mis à 'indisponible'")
    df = df.assign(status=status.where(~unknown, "indisponible"))
    return df


def clean_orders(orders, log):
    df = _drop(orders, orders.duplicated(), "orders - lignes en double", log)
    df = _drop(df, df["id"].duplicated(), "orders - id en double", log)
    # Dates are kept even if invalid (not used by the models): converted to NaT
    df = df.assign(date=pd.to_datetime(df["date"], errors="coerce"))
    return df


def clean_order_lines(lines, products, orders, log):
    df = _drop(lines, lines.duplicated(), "order_lines - lignes en double", log)

    # Quantity must be an integer > 0 -> otherwise drop the line
    df = df.assign(quantity=pd.to_numeric(df["quantity"], errors="coerce"))
    df = _drop(df, df["quantity"].isna() | (df["quantity"] <= 0),
               "order_lines - quantité manquante ou <= 0", log)
    df = df.assign(quantity=df["quantity"].astype(int))

    # Referential integrity: a line must point to an existing product and order
    df = _drop(df, ~df["product_id"].isin(products["id"]), "order_lines - product_id inconnu", log)
    df = _drop(df, ~df["order_id"].isin(orders["id"]), "order_lines - order_id inconnu", log)
    return df


def clean(data):
    """Return (cleaned data dict, list of logged decisions)."""
    log = []
    products = clean_products(data["products"], log)
    orders = clean_orders(data["orders"], log)
    # Lines are cleaned last: they depend on the cleaned products and orders
    lines = clean_order_lines(data["order_lines"], products, orders, log)

    # Orders left without any line carry no information -> drop
    orders = _drop(orders, ~orders["id"].isin(lines["order_id"]), "orders - commande sans ligne", log)

    cleaned = {"products": products.reset_index(drop=True),
               "orders": orders.reset_index(drop=True),
               "order_lines": lines.reset_index(drop=True)}
    return cleaned, log


if __name__ == "__main__":
    from data_loader import load_raw_data  # local import: avoids a circular import

    raw = load_raw_data()
    audit(raw)
    cleaned, log = clean(raw)
    print("\n===== cleaning log =====")
    print("\n".join(log) if log else "Aucun problème détecté.")
    for name in raw:
        print(f"{name}: {len(raw[name])} -> {len(cleaned[name])} lignes")
