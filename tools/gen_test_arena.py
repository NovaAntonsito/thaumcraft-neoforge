"""
Generates the floor the game tests run on (src/test/resources/data/thaumcraft/structure/arena.nbt): 15x7x15 with a grass floor.

Run from the project root:  python tools/gen_test_arena.py
"""
import os

import gen_ponder_nbt as nbt

nbt.OUT = os.path.join(os.path.dirname(__file__), "..", "src", "test", "resources", "data", "thaumcraft", "structure")
s = nbt.Structure(15, 7, 15)
s.floor("minecraft:grass_block")
s.save("arena.nbt")
