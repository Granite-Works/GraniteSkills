# -*- coding: utf-8 -*-
"""2.3.253 acceptance scope — same policy as upd_acceptance_252 with version pin."""
import runpy
from pathlib import Path

path = Path(__file__).with_name("upd_acceptance_252.py")
text = path.read_text(encoding="utf-8").replace('VERSION = "2.3.252"', 'VERSION = "2.3.253"')
ns = {}
exec(compile(text, str(path), "exec"), ns)
ns["main"]()