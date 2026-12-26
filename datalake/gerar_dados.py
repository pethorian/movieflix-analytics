"""Gera users.csv e ratings.csv sintéticos, com sujeira proposital para o ETL tratar.

Uso: python3 datalake/gerar_dados.py   (semente fixa: o resultado é sempre o mesmo)
"""
import csv
import random
from datetime import date, timedelta
from pathlib import Path

PASTA = Path(__file__).parent / "catalogo"
rng = random.Random(1751)

NOMES = "Ana Bruno Carla Diego Elisa Fábio Gabriela Hugo Isabela Jorge Lara Marcos Nina Otávio Paula Rafael Sofia Tiago Vera Yuri".split()
SOBRENOMES = "Silva Souza Costa Pereira Almeida Gómez Fernández Smith Johnson Martins Rocha Lopes".split()
# país: (peso, grafias que aparecem nos dados brutos)
PAISES = {
    "Brasil": (45, ["Brasil", "Brasil", "BR", "brazil"]),
    "Estados Unidos": (20, ["Estados Unidos", "USA", "EUA"]),
    "Portugal": (12, ["Portugal", "PT"]),
    "Argentina": (12, ["Argentina", "argentina"]),
    "México": (11, ["México", "Mexico"]),
}


def gravar(nome, cabecalho, linhas):
    with open(PASTA / nome, "w", newline="", encoding="utf-8") as f:
        escritor = csv.writer(f, lineterminator="\n")
        escritor.writerow(cabecalho)
        escritor.writerows(linhas)


with open(PASTA / "movies.csv", encoding="utf-8") as f:
    filmes = [linha["movie_id"] for linha in csv.DictReader(f)]

usuarios = []
for i in range(1, 201):
    pais = rng.choices(list(PAISES), [p[0] for p in PAISES.values()])[0]
    usuarios.append([i, f"{rng.choice(NOMES)} {rng.choice(SOBRENOMES)}",
                     rng.randint(1955, 2011), rng.choice(PAISES[pais][1])])
usuarios.append(usuarios[9])                         # duplicado
usuarios.append([201, "NULL", 1990, "Brasil"])       # sem nome
gravar("users.csv", ["user_id", "name", "birth_year", "country"], usuarios)

popularidade = {f: rng.paretovariate(1.3) for f in filmes}
qualidade = {f: rng.uniform(2.6, 4.6) for f in filmes}
avaliacoes = []
for usuario in range(1, 201):
    vistos = set(rng.choices(filmes, [popularidade[f] for f in filmes], k=rng.randint(5, 25)))
    for filme in sorted(vistos, key=int):
        nota = min(5, max(1, round(rng.gauss(qualidade[filme], 0.9))))
        dia = date(2026, 1, 1) + timedelta(days=rng.randint(0, 333))
        avaliacoes.append([usuario, filme, f"{nota}.0" if rng.random() < 0.1 else nota, dia])
for linha in rng.sample(avaliacoes, 20):
    avaliacoes.append(list(linha))                   # duplicadas
for linha in rng.sample(avaliacoes, 15):
    linha[2] = "NULL"                                # sem nota
for linha in rng.sample(avaliacoes, 10):
    linha[2] = 11                                    # fora da escala
avaliacoes.append([999, 1, 4, "2026-05-05"])         # usuário inexistente
gravar("ratings.csv", ["user_id", "movie_id", "rating", "rated_at"], avaliacoes)
