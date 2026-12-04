"""Builds core/ai/src/eval/categorization_200.json: 200 synthetic, hand-labelled expenses.

Three tiers so the score is honest:
- "known": merchant is a brand or generic word the keyword table knows.
- "note": unknown merchant, the note carries the signal.
- "hard": unknown merchant and weak/no note. Rules should mostly miss these; Nano may not.
Deterministic (fixed seed). Run: python tools/generate_eval_set.py
"""
import json
import random
from pathlib import Path

random.seed(20261203)

KNOWN = {
    "food": ["Bembos Larco", "KFC Jockey Plaza", "Starbucks Miraflores", "Pollería El Rancho", "Chifa Wa Lok",
             "Cevichería Punto Azul", "La Lucha Sanguchería", "Rappi*Restaurante", "PedidosYa", "Norkys Surco",
             "Pizzería Il Postino", "Dunkin San Isidro"],
    "groceries": ["Wong San Isidro", "Plaza Vea Brasil", "Tottus Primavera", "Vivanda Benavides", "Makro Surquillo",
                  "Mass Lince", "Tambo+ Av. Arequipa", "Oxxo Miraflores", "Mercado N1 Surquillo", "Minimarket Don Lucho"],
    "transport": ["Uber *Trip", "Cabify", "DiDi Rides", "InDriver", "Metropolitano Recarga", "Primax Javier Prado",
                  "Repsol Av. Brasil", "Estacionamiento Los Portales", "Peaje Panamericana Sur", "Taxi Satelital"],
    "utilities": ["Luz del Sur? no", "Enel Distribución", "Sedapal", "Cálidda", "Movistar Hogar", "Claro Postpago",
                  "Entel Perú", "Bitel", "Alquiler depto", "Mantenimiento Condominio"],
    "health": ["Inkafarma", "Mifarma", "Boticas Perú", "Clínica Ricardo Palma", "Sanna Clínica San Borja",
               "Laboratorio Roe? no", "Dentista Dra. Pérez", "Óptica GMO", "Auna Oncosalud", "Farmacia Universal"],
    "entertainment": ["Cineplanet Alcázar", "Cinemark Jockey", "Netflix.com", "Spotify", "Disney Plus", "Steam Games",
                      "PlayStation Network", "Teleticket", "Joinnus Concierto", "Bar Ayahuasca"],
    "shopping": ["Saga Falabella", "Ripley Miraflores", "Oechsle", "Zara Jockey", "MercadoLibre", "Amazon Mktp",
                 "Promart Homecenter", "Sodimac", "Coolbox", "Hiraoka"],
    "education": ["UPC Pensión", "PUCP Matrícula", "Universidad de Lima", "Instituto Cultural Peruano", "Udemy",
                  "Coursera", "Platzi", "Librería Crisol", "Colegio San Agustín", "Academia Pamer"],
}
# A few entries above carry a deliberate "? no": rename them so they stay realistic.
KNOWN["utilities"][0] = "Recibo de luz Luz del Sur"
KNOWN["health"][5] = "Laboratorio Roe"

NOTE = {
    "food": [("Comercial Rosita", "almuerzo menú"), ("Inversiones Q&R", "cena con amigos"), ("Kiosko Juanita", "desayuno"),
             ("Don Pepe", "anticuchos"), ("Yape a Carlos", "pizza compartida"), ("La Esquina", "café y postre")],
    "groceries": [("Comercial Hnos. Vega", "abarrotes de la semana"), ("Puesto 45", "verduras y frutas"),
                  ("Distribuidora Sur", "supermercado"), ("Yape a Rosa", "bodega")],
    "transport": [("Yape a Jorge", "taxi al aeropuerto"), ("Recarga Lima Pass", "pasaje bus"), ("Servicentro Norte", "gasolina"),
                  ("Plin a Luis", "colectivo")],
    "utilities": [("BBVA Pago Servicios", "recibo de agua"), ("Interbank Pagos", "internet fibra"),
                  ("Yape a propietaria", "alquiler diciembre"), ("Agente BCP", "recibo de gas")],
    "health": [("Centro Médico Vida", "consulta médica"), ("Yape a Dra. Ruiz", "consulta dentista"),
               ("Policlínico Santa Fe", "laboratorio análisis"), ("Comercial Salud Total", "farmacia")],
    "entertainment": [("Lima Eventos SAC", "concierto"), ("Yape a Diego", "entradas de cine"),
                      ("Club Social", "karaoke"), ("Ticketera Online", "teatro")],
    "shopping": [("Galería Gamarra 12", "ropa"), ("Yape a Ana", "regalo cumpleaños"), ("Importaciones Lee", "zapatillas"),
                 ("Stand 205", "tienda de accesorios")],
    "education": [("Yape a profesora", "clases de inglés curso"), ("Editorial Norma", "libros colegio"),
                  ("Centro de Idiomas", "matrícula ciclo"), ("Taller Arte Vivo", "taller de pintura")],
}

HARD = [
    ("Yape a Carlos", "", "food"), ("Plin a María", "", "groceries"), ("Transferencia BCP", "", "utilities"),
    ("Pago POS 4521", "", "shopping"), ("Comercial JR EIRL", "", "groceries"), ("Inversiones Tito SAC", "", "food"),
    ("Yape a Pedro", "devolución", "other"), ("Retiro cajero", "", "other"), ("Donación parroquia", "", "other"),
    ("Regalo boda", "sobre", "other"), ("Corte de cabello", "", "other"), ("Lavandería Express", "", "other"),
    ("Veterinaria Mascotas", "vacuna perro", "other"), ("Notaría Paino", "legalización", "other"),
    ("Cuota club", "", "entertainment"), ("Gimnasio Smart Fit", "mensualidad", "health"),
    ("Mototaxi", "", "transport"), ("Mercadito Surco", "", "groceries"), ("Sanguchería Lalo", "", "food"),
    ("Juguetería Kids", "", "shopping"), ("Servicio técnico laptop", "", "other"), ("Seguro vehicular", "", "transport"),
    ("Cumpleaños Lucía", "torta", "food"), ("Delivery Glovo", "", "food"), ("Spa Relax", "masaje", "health"),
    ("Clases de natación", "", "education"), ("Pago tarjeta", "", "other"), ("Feria del libro", "", "education"),
    ("Agua San Luis bidón", "", "groceries"), ("Propina", "", "other"),
]

rows = []
def add(merchant, note, category, tier):
    rows.append({"merchant": merchant, "note": note, "amount": round(random.uniform(3, 450), 2),
                 "expected": category, "tier": tier})

for cat, merchants in KNOWN.items():
    for m in merchants:
        add(m, random.choice(["", "", "", "pago"]), cat, "known")
for cat, pairs in NOTE.items():
    for m, n in pairs:
        add(m, n, cat, "note")
for m, n, cat in HARD:
    add(m, n, cat, "hard")

# Top up to exactly 200 with variants of known merchants (different branches).
branches = ["Surco", "La Molina", "Callao", "Chorrillos", "Los Olivos", "Barranco", "Ate", "SJL"]
pool = [(m, c) for c, ms in KNOWN.items() for m in ms]
while len(rows) < 200:
    m, c = random.choice(pool)
    add(f"{m.split()[0]} {random.choice(branches)}", "", c, "known")
rows = rows[:200]

out = Path(__file__).resolve().parents[1] / "core/ai/src/eval/categorization_200.json"
out.write_text(json.dumps(rows, ensure_ascii=False, indent=1), encoding="utf-8")
tiers = {}
for r in rows:
    tiers[r["tier"]] = tiers.get(r["tier"], 0) + 1
print(len(rows), tiers)
