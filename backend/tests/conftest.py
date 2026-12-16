import sys
from pathlib import Path

# Lisätään backend-kansio polkuun, jotta testit löytävät app.py:n ja scrapes.py:n.
sys.path.insert(0, str(Path(__file__).resolve().parent.parent))
