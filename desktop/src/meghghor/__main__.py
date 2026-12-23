import os, sys
HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
sys.path.insert(0, ROOT)
LIB = os.path.join(ROOT, "lib")
if os.path.isdir(LIB):
    sys.path.insert(0, LIB)
from meghghor.app import main
main()
