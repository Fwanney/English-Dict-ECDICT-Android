#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""Build SQLite database from ECDICT CSV and lemma data for Android app."""

import csv
import os
import re
import sqlite3
import sys
import time


def stripword(word):
    return (''.join([n for n in word if n.isalnum()])).lower()


def create_tables(conn):
    conn.executescript('''
        CREATE TABLE IF NOT EXISTS "stardict" (
            "id" INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL UNIQUE,
            "word" VARCHAR(64) COLLATE NOCASE NOT NULL UNIQUE,
            "sw" VARCHAR(64) COLLATE NOCASE NOT NULL,
            "phonetic" VARCHAR(64),
            "definition" TEXT,
            "translation" TEXT,
            "pos" VARCHAR(16),
            "collins" INTEGER DEFAULT(0),
            "oxford" INTEGER DEFAULT(0),
            "tag" VARCHAR(64),
            "bnc" INTEGER DEFAULT(NULL),
            "frq" INTEGER DEFAULT(NULL),
            "exchange" TEXT,
            "detail" TEXT,
            "audio" TEXT
        );

        CREATE TABLE IF NOT EXISTS "lemmas" (
            "id" INTEGER PRIMARY KEY AUTOINCREMENT,
            "inflected" VARCHAR(64) COLLATE NOCASE NOT NULL UNIQUE,
            "lemma" VARCHAR(64) COLLATE NOCASE NOT NULL
        );
    ''')
    conn.commit()


def create_indexes(conn):
    conn.executescript('''
        CREATE UNIQUE INDEX IF NOT EXISTS "stardict_1" ON stardict (id);
        CREATE UNIQUE INDEX IF NOT EXISTS "stardict_2" ON stardict (word);
        CREATE INDEX IF NOT EXISTS "stardict_3" ON stardict (sw, word collate nocase);
        CREATE UNIQUE INDEX IF NOT EXISTS "lemmas_1" ON lemmas (inflected);
        CREATE INDEX IF NOT EXISTS "lemmas_2" ON lemmas (lemma);
    ''')
    conn.commit()


def safe_int(val, default=None):
    if val is None or val == '' or (isinstance(val, str) and val.strip() == ''):
        return default
    try:
        return int(val)
    except (ValueError, TypeError):
        return default


CSV_PATH = os.path.join(
    os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
    'ECDICT-master', 'ECDICT-master', 'ecdict.csv'
)
LEMMA_PATH = os.path.join(
    os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
    'ECDICT-master', 'ECDICT-master', 'lemma.en.txt'
)
OUTPUT_DIR = os.path.join(
    os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
    'app', 'src', 'main', 'assets'
)
OUTPUT_PATH = os.path.join(OUTPUT_DIR, 'dict.db')


def main():
    print(f"CSV source: {CSV_PATH}")
    print(f"Lemma source: {LEMMA_PATH}")
    print(f"Output: {OUTPUT_PATH}")

    os.makedirs(OUTPUT_DIR, exist_ok=True)

    if os.path.exists(OUTPUT_PATH):
        os.remove(OUTPUT_PATH)
        print("Removed existing database.")

    conn = sqlite3.connect(OUTPUT_PATH)
    conn.execute("PRAGMA page_size = 4096")
    conn.execute("PRAGMA cache_size = -16000")
    conn.execute("PRAGMA synchronous = OFF")
    conn.execute("PRAGMA journal_mode = OFF")

    create_tables(conn)

    # --- Import dict data ---
    print("Importing dictionary data...")
    t0 = time.time()
    count = 0

    with open(CSV_PATH, 'r', encoding='utf-8') as f:
        reader = csv.reader(f)
        header = next(reader)  # skip header row

        conn.execute("BEGIN TRANSACTION")
        for row in reader:
            if len(row) < 1:
                continue
            word = row[0].strip()
            if not word:
                continue

            sw = stripword(word)
            phonetic = row[1].strip() if len(row) > 1 and row[1] else None
            definition = row[2].strip() if len(row) > 2 and row[2] else None
            translation = row[3].strip() if len(row) > 3 and row[3] else None
            pos = row[4].strip() if len(row) > 4 and row[4] else None
            collins = safe_int(row[5], 0) if len(row) > 5 else 0
            oxford = safe_int(row[6], 0) if len(row) > 6 else 0
            tag = row[7].strip() if len(row) > 7 and row[7] else None
            bnc = safe_int(row[8]) if len(row) > 8 else None
            frq = safe_int(row[9]) if len(row) > 9 else None
            exchange = row[10].strip() if len(row) > 10 and row[10] else None
            detail = row[11].strip() if len(row) > 11 and row[11] else None
            audio = row[12].strip() if len(row) > 12 and row[12] else None

            try:
                conn.execute(
                    '''INSERT INTO stardict
                       (word, sw, phonetic, definition, translation, pos,
                        collins, oxford, tag, bnc, frq, exchange, detail, audio)
                       VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)''',
                    (word, sw, phonetic, definition, translation, pos,
                     collins, oxford, tag, bnc, frq, exchange, detail, audio)
                )
                count += 1
                if count % 100000 == 0:
                    conn.execute("COMMIT")
                    elapsed = time.time() - t0
                    print(f"  {count} rows... ({elapsed:.1f}s)")
                    conn.execute("BEGIN TRANSACTION")
            except sqlite3.IntegrityError:
                continue  # skip duplicates

        conn.execute("COMMIT")

    elapsed = time.time() - t0
    print(f"Imported {count} dictionary entries in {elapsed:.1f}s")

    # --- Import lemma data ---
    print("Importing lemma data...")
    t0 = time.time()
    lemma_count = 0

    with open(LEMMA_PATH, 'r', encoding='utf-8') as f:
        conn.execute("BEGIN TRANSACTION")
        for line in f:
            line = line.strip()
            if not line or line.startswith(';'):
                continue

            match = re.match(r'^(.+?)/\d+\s*->\s*(.+)$', line)
            if not match:
                continue

            lemma = match.group(1).strip().lower()
            inflected_str = match.group(2).strip()

            for inflected in inflected_str.split(','):
                inflected = inflected.strip().lower()
                if not inflected or inflected == lemma:
                    continue
                try:
                    conn.execute(
                        "INSERT INTO lemmas (inflected, lemma) VALUES (?, ?)",
                        (inflected, lemma)
                    )
                    lemma_count += 1
                except sqlite3.IntegrityError:
                    continue

            if lemma_count % 50000 == 0:
                conn.execute("COMMIT")
                elapsed = time.time() - t0
                print(f"  {lemma_count} lemmas... ({elapsed:.1f}s)")
                conn.execute("BEGIN TRANSACTION")

        conn.execute("COMMIT")

    elapsed = time.time() - t0
    print(f"Imported {lemma_count} lemma mappings in {elapsed:.1f}s")

    # --- Create indexes ---
    print("Creating indexes...")
    t0 = time.time()
    create_indexes(conn)
    print(f"Indexes created in {time.time() - t0:.1f}s")

    # --- Optimize ---
    print("Vacuuming...")
    conn.execute("VACUUM")
    conn.close()

    size_mb = os.path.getsize(OUTPUT_PATH) / (1024 * 1024)
    print(f"\nDatabase built successfully: {OUTPUT_PATH} ({size_mb:.1f} MB)")

    # Verify
    conn = sqlite3.connect(OUTPUT_PATH)
    cursor = conn.cursor()
    cursor.execute("SELECT COUNT(*) FROM stardict")
    dict_rows = cursor.fetchone()[0]
    cursor.execute("SELECT COUNT(*) FROM lemmas")
    lemma_rows = cursor.fetchone()[0]
    conn.close()
    print(f"Verification: {dict_rows} dict entries, {lemma_rows} lemma mappings")


if __name__ == '__main__':
    main()
