"""Shared pytest fixtures.

The session fixtures rebuild a disposable test database
(``PG_TEST_DATABASE``, default <PGDATABASE>_test) from the SQL files, import
the real WFP snapshot as ``emp_importer``, and then load the synthetic
edge-case fixtures from ``sql/seed_test_data.sql`` (record_origin = 'test',
year 2030). The real database is never touched by the tests.
"""
from __future__ import annotations

import re
from typing import Any, Callable

import psycopg
import pytest

from src import db
from src.config import Settings, load_settings
from src.importer import run_import


def _identifier(name: str) -> str:
    if not re.fullmatch(r"[A-Za-z_][A-Za-z0-9_]*", name):
        raise pytest.UsageError(f"Invalid test database name: {name!r}")
    return name


@pytest.fixture(scope="session")
def settings() -> Settings:
    return load_settings()


@pytest.fixture(scope="session")
def test_settings(settings: Settings) -> Settings:
    return settings.with_database(_identifier(settings.test_database))


@pytest.fixture(scope="session")
def test_db(test_settings: Settings):
    """Recreate the disposable test database and apply every SQL file and role."""
    admin = test_settings.admin
    maintenance = admin.for_db("postgres")
    name = admin.dbname
    db.run_psql(maintenance, sql=f'DROP DATABASE IF EXISTS "{name}" WITH (FORCE);', settings=test_settings)
    db.run_psql(maintenance, sql=f'CREATE DATABASE "{name}";', settings=test_settings)
    db.apply_schema(test_settings, admin)
    yield test_settings
    try:
        db.run_psql(maintenance, sql=f'DROP DATABASE IF EXISTS "{name}" WITH (FORCE);', settings=test_settings)
    except Exception:
        pass


@pytest.fixture(scope="session", autouse=True)
def first_import(test_db: Settings):
    """Import the real snapshot once per session, then load synthetic fixtures."""
    report = run_import(
        test_db.importer,
        prices_path=test_db.data_dir / "wfp_food_prices_eth.csv",
        markets_path=test_db.data_dir / "wfp_markets_eth.csv",
    )
    assert report.status == "COMPLETED"
    assert report.rows_read_prices == 66125
    assert report.observations_inserted == 66125
    assert report.observations_rejected == 0
    db.run_psql(test_db.admin, file=test_db.sql_dir / "seed_test_data.sql", settings=test_db)
    return report


def _connect(cfg):
    return lambda: db.connect(cfg, autocommit=True)


@pytest.fixture
def admin_conn(test_settings: Settings):
    conn = db.connect(test_settings.admin, autocommit=True)
    try:
        yield conn
    finally:
        conn.close()


@pytest.fixture
def analyst_conn(test_settings: Settings):
    conn = db.connect(test_settings.analyst, autocommit=True)
    try:
        yield conn
    finally:
        conn.close()


@pytest.fixture
def reviewer_conn(test_settings: Settings):
    conn = db.connect(test_settings.reviewer, autocommit=True)
    try:
        yield conn
    finally:
        conn.close()


@pytest.fixture
def importer_conn(test_settings: Settings):
    conn = db.connect(test_settings.importer, autocommit=True)
    try:
        yield conn
    finally:
        conn.close()


@pytest.fixture
def review_reset(admin_conn):
    """Start a review test with empty review tables. Source observations are never touched."""
    admin_conn.execute("TRUNCATE review_audit, review_case_history, review_cases RESTART IDENTITY")
    yield


@pytest.fixture
def obs_lookup(admin_conn) -> Callable[..., int]:
    """Return the observation_id of one Group 3 series observation (origin wfp or test)."""

    def lookup(obs_date: str, market_id: int, origin: str = "wfp") -> int:
        row = db.fetch_one(
            admin_conn,
            """
            SELECT o.observation_id
            FROM source_observations o
            JOIN price_series s ON s.series_id = o.series_id
            WHERE o.record_origin = %s AND o.obs_date = %s AND o.market_id = %s
              AND s.commodity_id = 52 AND s.unit = 'KG' AND s.pricetype = 'Retail'
              AND s.currency = 'ETB' AND s.priceflag = 'actual'
            """,
            (origin, obs_date, market_id),
        )
        assert row is not None, f"No observation for {obs_date} market {market_id} origin {origin}"
        return row["observation_id"]

    return lookup


def observation_price(conn: psycopg.Connection, observation_id: int) -> Any:
    from src import db as _db

    return _db.fetch_one(conn, "SELECT price FROM source_observations WHERE observation_id = %s", (observation_id,))["price"]
