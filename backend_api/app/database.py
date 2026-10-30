import sys
from sqlalchemy import create_engine, text
from sqlalchemy.orm import sessionmaker, DeclarativeBase
from .config import DATABASE_URL, BASE_DIR

def _init_engine():
    # Attempt connecting to configured DATABASE_URL (MySQL / XAMPP)
    try:
        test_engine = create_engine(DATABASE_URL, pool_pre_ping=True, future=True)
        with test_engine.connect() as conn:
            conn.execute(text("SELECT 1"))
        print(f"[Database] Connected to primary database: {DATABASE_URL.split('@')[-1]}")
        return test_engine
    except Exception as e:
        if "sqlite" not in DATABASE_URL.lower():
            sqlite_path = BASE_DIR / "thermal_db.db"
            sqlite_url = f"sqlite:///{sqlite_path.as_posix()}"
            print(f"[Database] Warning: Cannot connect to MySQL ({e}). Falling back to local SQLite at {sqlite_path}", file=sys.stderr)
            return create_engine(sqlite_url, connect_args={"check_same_thread": False}, future=True)
        raise

engine = _init_engine()
SessionLocal = sessionmaker(bind=engine, autoflush=False, autocommit=False, future=True)

class Base(DeclarativeBase):
    pass

def get_db():
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()

