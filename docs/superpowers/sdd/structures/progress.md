# Lane structures: progress

Branch `lane-structures` (from origin/dev cfdc953f). Source of the work: FAIL rows in
`docs/superpowers/sdd/final-review/world.md` (Hanging Air Temple, badgermole cavern, Fire Nation prison).

## Group 1: Hanging Air Temple rebuild
- Status: in progress (implementer sub-agent rebuilding `build_scripts/air/generate_hanging_temple.py`).
- Constraints kept: template 100x104x80, GameTest coordinates (presiding master 58,82,35; master seat
  58,82,32; adept chests 13/33,81,26 and 33,81,42; 4 bison paintings), checks() walkability and
  invisible-from-above.

## Resume point
- Next: finish Group 1 (render, judge, tests, READY), then Group 2.
