# scripts/generate_data.py
"""
Generates a synthetic e-commerce dataset with a "hidden truth":
- 5 product universes
- each customer has a preferred universe
- ~80% of an order's products come from that universe, ~20% at random (noise)
- uneven product popularity (Zipf-like distribution)
- ~10% of products unavailable

Outputs (in data/): products.csv, customers.csv, orders.csv, order_lines.csv
"""
import random
from datetime import datetime, timedelta
from pathlib import Path

import pandas as pd

random.seed(42)  # always produce the same data

DATA_DIR = Path(__file__).resolve().parent.parent / "data"

NOISE_RATE = 0.20          # share of products drawn outside the universe
UNAVAILABLE_RATE = 0.10    # share of unavailable products
ZIPF_EXPONENT = 1.1        # the higher, the more a few products dominate

# For each universe: keywords for descriptions, products (name, reference price in €)
UNIVERS = {
    "running": {
        "mots": ["course", "foulée", "respirant", "léger", "trail", "marathon", "amorti"],
        "produits": [
            ("Chaussures running", 120), ("Chaussettes techniques", 12), ("Gourde souple", 15),
            ("Brassard smartphone", 18), ("Ceinture porte-bidon", 25), ("Montre GPS", 200),
            ("Short de course", 30), ("Tee-shirt respirant", 25), ("Casquette running", 20),
            ("Lampe frontale", 40), ("Veste coupe-vent", 70), ("Gel énergétique", 3),
        ],
    },
    "bureau": {
        "mots": ["ergonomique", "télétravail", "productivité", "bureau", "confort", "écran"],
        "produits": [
            ("Clavier mécanique", 90), ("Souris sans fil", 30), ("Tapis de souris", 10),
            ("Support d'écran", 45), ("Lampe de bureau", 35), ("Repose-poignets", 15),
            ("Webcam HD", 60), ("Casque audio micro", 80), ("Hub USB-C", 35), ("Organiseur de bureau", 20),
            ("Repose-pieds", 30),
        ],
    },
    "cuisine": {
        "mots": ["cuisine", "recette", "inox", "pâtisserie", "chef", "cuisson"],
        "produits": [
            ("Poêle antiadhésive", 35), ("Couteau de chef", 60), ("Planche à découper", 20),
            ("Fouet inox", 8), ("Balance de cuisine", 25), ("Moule à gâteau", 15),
            ("Spatule silicone", 7), ("Casserole inox", 40), ("Tablier de cuisine", 18),
            ("Râpe multifonction", 15),
        ],
    },
    "jardin": {
        "mots": ["jardin", "plantes", "potager", "extérieur", "arrosage", "semis"],
        "produits": [
            ("Sécateur", 25), ("Arrosoir 10L", 15), ("Gants de jardinage", 10), ("Terreau universel", 9),
            ("Graines de tomates", 3), ("Pot en terre cuite", 12), ("Tuyau d'arrosage", 30),
            ("Râteau", 20), ("Transplantoir", 8), ("Kit de semis", 15),
        ],
    },
    "gaming": {
        "mots": ["jeu", "gamer", "RGB", "manette", "console", "compétition"],
        "produits": [
            ("Manette sans fil", 65), ("Casque gaming", 90), ("Chaise gaming", 250),
            ("Tapis de souris XXL", 25), ("Souris gaming RGB", 60), ("Clavier gaming RGB", 110),
            ("Carte cadeau jeux", 50), ("Support manette", 15), ("Barre lumineuse LED", 35),
        ],
    },
}

DESCRIPTION_TEMPLATES = [
    "{nom} – univers {m1}, {m2} et {m3}.",
    "{nom} : pensé pour {m1} et {m2}. Mots-clés : {m3}.",
    "{nom}. Idéal côté {m1}, {m2}, {m3}.",
]


def _description(nom, mots):
    m1, m2, m3 = random.sample(mots, 3)
    tpl = random.choice(DESCRIPTION_TEMPLATES)
    return tpl.format(nom=nom, m1=m1, m2=m2, m3=m3)


def generate_products():
    rows = []
    pid = 1
    for univers, info in UNIVERS.items():
        for nom, prix_ref in info["produits"]:
            rows.append({
                "id": pid,
                "name": nom,
                "description": _description(nom, info["mots"]),
                "price": round(prix_ref * random.uniform(0.85, 1.15), 2),
                "status": "indisponible" if random.random() < UNAVAILABLE_RATE else "disponible",
                "univers": univers,  # hidden column: the truth to rediscover
            })
            pid += 1
    products = pd.DataFrame(rows)

    # Popularity: Zipf-like weight based on a random rank
    # (rank 1 weighs much more than rank 50)
    ranks = list(range(1, len(products) + 1))
    random.shuffle(ranks)
    products["popularity"] = [1 / (r ** ZIPF_EXPONENT) for r in ranks]
    return products


def generate_customers(n=1000):
    univers = list(UNIVERS.keys())
    return pd.DataFrame({
        "id": range(1, n + 1),
        "univers_prefere": [random.choice(univers) for _ in range(n)],  # hidden
    })


def _weighted_sample_without_replacement(ids, weights, k):
    """Draw k distinct ids, proportionally to their weights."""
    ids, weights = list(ids), list(weights)
    chosen = []
    for _ in range(min(k, len(ids))):
        i = random.choices(range(len(ids)), weights=weights)[0]
        chosen.append(ids.pop(i))
        weights.pop(i)
    return chosen


def generate_orders(customers, products, n=20000):
    # Products indexed by universe: (ids, popularity weights)
    by_univers = {
        u: (grp["id"].tolist(), grp["popularity"].tolist())
        for u, grp in products.groupby("univers")
    }
    all_ids = products["id"].tolist()
    all_weights = products["popularity"].tolist()

    start = datetime(2025, 1, 1)
    span_seconds = int(timedelta(days=365).total_seconds())

    cust_ids = customers["id"].tolist()
    cust_univers = dict(zip(customers["id"], customers["univers_prefere"]))

    orders, lines = [], []
    line_id = 1
    for order_id in range(1, n + 1):
        cid = random.choice(cust_ids)
        date = start + timedelta(seconds=random.randrange(span_seconds))
        orders.append({"id": order_id, "customer_id": cid,
                       "date": date.strftime("%Y-%m-%d %H:%M:%S")})

        nb_items = random.randint(1, 5)
        n_noise = sum(random.random() < NOISE_RATE for _ in range(nb_items))
        n_fav = nb_items - n_noise

        fav_ids, fav_w = by_univers[cust_univers[cid]]
        picked = _weighted_sample_without_replacement(fav_ids, fav_w, n_fav)

        # Noise: any product, excluding those already picked
        rest = [(i, w) for i, w in zip(all_ids, all_weights) if i not in picked]
        if n_noise and rest:
            r_ids, r_w = zip(*rest)
            picked += _weighted_sample_without_replacement(r_ids, r_w, n_noise)

        for pid in picked:
            lines.append({"id": line_id, "order_id": order_id,
                          "product_id": pid, "quantity": random.randint(1, 3)})
            line_id += 1

    return pd.DataFrame(orders), pd.DataFrame(lines)


if __name__ == "__main__":
    DATA_DIR.mkdir(parents=True, exist_ok=True)

    products = generate_products()
    customers = generate_customers()
    orders, order_lines = generate_orders(customers, products)

    # Popularity is only used for generation: don't export it
    products.drop(columns="popularity").to_csv(DATA_DIR / "products.csv", index=False)
    customers.to_csv(DATA_DIR / "customers.csv", index=False)
    orders.to_csv(DATA_DIR / "orders.csv", index=False)
    order_lines.to_csv(DATA_DIR / "order_lines.csv", index=False)

    print(f"products    : {len(products)} lignes "
          f"({(products['status'] == 'indisponible').sum()} indisponibles)")
    print(f"customers   : {len(customers)} lignes")
    print(f"orders      : {len(orders)} lignes")
    print(f"order_lines : {len(order_lines)} lignes")
    print(f"→ fichiers écrits dans {DATA_DIR}")
