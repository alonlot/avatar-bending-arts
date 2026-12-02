"""Converts the world lanes' NPC spawn markers into this lane's data files (NPC/Avatar spec 2.1):
src/main/resources/data/avatarbending/npc_settlements/<template>.json, one per structure template,
in template-local feet coordinates. SettlementPopulator places them with each structure piece's
origin and rotation. Sources (owned by the world lanes, read-only here):
  docs/superpowers/sdd/earth-world/npc_spawns/<template>.json   ({role, pos, note}, list or {structure, spawns})
  docs/superpowers/sdd/water-world/npc_points.json              ({template: [{role, x, y, z, facing}]})
  src/main/resources/data/avatarbending/air_npc_spawns/*.json   (air-world, when it reaches dev)
Creature markers (role 'creature:...') belong to lane-creatures and are skipped.
Canon characters named by a marker (a chief, a master, a princess) become ORIGINAL unnamed NPCs:
the mod never recreates the show's characters.
Run from the repo root: python3 build_scripts/npc/build_settlement_markers.py"""
import glob, json, os

OUT = 'src/main/resources/data/avatarbending/npc_settlements'

# marker role -> (rank, npc role, display-name lang key or '')
ROLES = {
    # earth
    'guard': ('SOLDIER', 'WARRIOR', ''), 'gate_earthbender': ('VETERAN', 'WARRIOR', ''),
    'academy_master': ('NAMED_MASTER', 'WARRIOR', 'npc.avatarbending.name.master_dao_shen'),
    'student': ('RECRUIT', 'WARRIOR', ''), 'merchant': ('RECRUIT', 'CIVILIAN', ''),
    'farmer': ('RECRUIT', 'CIVILIAN', ''), 'townsfolk': ('RECRUIT', 'CIVILIAN', ''),
    'noble': ('RECRUIT', 'CIVILIAN', ''), 'monk': ('MASTER', 'SAGE', ''),
    'lava_master': ('MASTER', 'WARRIOR', 'npc.avatarbending.name.master_ostrin_kell'),
    'rumble_fighter': ('VETERAN', 'WARRIOR', ''), 'rumble_announcer': ('RECRUIT', 'CIVILIAN', ''),
    'rumble_spectator': ('RECRUIT', 'CIVILIAN', ''), 'chute_operator': ('SOLDIER', 'WARRIOR', ''),
    'king': ('MASTER', 'SAGE', 'npc.avatarbending.name.mountain_king'), 'dai_li': ('MASTER', 'AGENT', ''),
    # water
    'armory_warrior': ('VETERAN', 'WARRIOR', ''), 'canoe_bender': ('SOLDIER', 'WARRIOR', ''),
    'warrior': ('SOLDIER', 'WARRIOR', ''), 'healer': ('MASTER', 'HEALER', ''),
    'child': ('RECRUIT', 'CIVILIAN', ''), 'villager': ('RECRUIT', 'CIVILIAN', ''),
    'skiff_poler': ('SOLDIER', 'WARRIOR', ''), 'southern_elder': ('MASTER', 'SAGE', ''),
    'swamp_child': ('RECRUIT', 'CIVILIAN', ''), 'swamp_elder': ('MASTER', 'SAGE', ''),
    'swamp_villager': ('SOLDIER', 'WARRIOR', ''),
    # canon characters -> original stand-ins
    'chief_arnook': ('MASTER', 'SAGE', 'npc.avatarbending.name.tribe_chief'),
    'pakku': ('NAMED_MASTER', 'WARRIOR', 'npc.avatarbending.name.master_sedna'),
    'princess_yue': ('RECRUIT', 'CIVILIAN', ''),
}
# air-world groups (group name -> rank, npc role, name). Creature groups live under 'creatures' and are skipped.
AIR_ROLES = {
    'monk_elder_sanctuary': ('NAMED_MASTER', 'MONK', 'npc.avatarbending.name.master_kelsang'),
    'monk_elder_anointing': ('NAMED_MASTER', 'MONK', 'npc.avatarbending.name.master_tenrin'),
    'monk_librarian': ('MASTER', 'SAGE', ''), 'monk_pai_sho': ('MASTER', 'SAGE', ''),
    'avatar_quarters_keeper': ('MASTER', 'SAGE', ''), 'statue_hall_keeper': ('MASTER', 'SAGE', ''),
    'monk_cloister_cells': ('SOLDIER', 'MONK', ''), 'monk_wind_hallway': ('SOLDIER', 'MONK', ''),
    'monk_plaza': ('SOLDIER', 'MONK', ''), 'monk_meditation_terrace': ('SOLDIER', 'MONK', ''),
    'meditation_pinnacles': ('SOLDIER', 'MONK', ''), 'meditation_circle': ('SOLDIER', 'MONK', ''),
    'garden_monks': ('SOLDIER', 'MONK', ''), 'gallery_monks': ('SOLDIER', 'MONK', ''),
    'echo_chamber_monk': ('SOLDIER', 'MONK', ''), 'zephyr_yard_meditators': ('SOLDIER', 'MONK', ''),
    'gatekeeper_torii': ('VETERAN', 'MONK', ''), 'bridge_watch': ('VETERAN', 'MONK', ''),
    'glider_platform_watch': ('VETERAN', 'MONK', ''), 'sanctuary_guardian': ('VETERAN', 'MONK', ''),
    'trainer_gates': ('VETERAN', 'MONK', ''), 'trainer_pole_field': ('VETERAN', 'MONK', ''),
    'trainer_bagua': ('VETERAN', 'MONK', ''), 'trainer_obstacle': ('VETERAN', 'MONK', ''),
    'trainer_straw': ('VETERAN', 'MONK', ''),
    'airball_players': ('RECRUIT', 'CIVILIAN', ''), 'pilgrims_leaf_courtyard': ('RECRUIT', 'CIVILIAN', ''),
    'bison_keeper_stables': ('RECRUIT', 'CIVILIAN', ''),
}
FACING = {'north', 'south', 'east', 'west'}


def write(template, nation, points):
    os.makedirs(OUT, exist_ok=True)
    name = template.split(':', 1)[1].replace('/', '_')
    with open(os.path.join(OUT, name + '.json'), 'w') as fh:
        json.dump({'template': template, 'nation': nation, 'points': points}, fh, indent=1)
        fh.write('\n')
    return name, len(points)


def point(role, x, y, z, facing='south'):
    if role.startswith('creature:'):
        return None
    if role not in ROLES:
        raise SystemExit('unmapped marker role: ' + role)
    rank, npc_role, name = ROLES[role]
    return {'marker': role, 'x': x, 'y': y, 'z': z, 'facing': facing if facing in FACING else 'south',
            'rank': rank, 'role': npc_role, 'name': name}


def main():
    done = []
    for f in sorted(glob.glob('docs/superpowers/sdd/earth-world/npc_spawns/*.json')):
        d = json.load(open(f))
        spawns = d['spawns'] if isinstance(d, dict) else d
        template = d.get('structure') if isinstance(d, dict) else None
        template = template or 'avatarbending:earth/' + os.path.basename(f)[:-5]
        pts = [p for p in (point(s['role'], *s['pos']) for s in spawns) if p]
        done.append(write(template, 'earth', pts))
    w = 'docs/superpowers/sdd/water-world/npc_points.json'
    if os.path.exists(w):
        for t, spawns in json.load(open(w)).items():
            pts = [p for p in (point(s['role'], s['x'], s['y'], s['z'], s.get('facing', 'south')) for s in spawns) if p]
            if pts:
                done.append(write('avatarbending:water/' + t, 'water', pts))
    for f in sorted(glob.glob('src/main/resources/data/avatarbending/air_npc_spawns/*.json')):
        d = json.load(open(f))
        pts = []
        for group, positions in d['spawns'].items():
            if group not in AIR_ROLES:
                raise SystemExit('unmapped air group: ' + group)
            rank, npc_role, name = AIR_ROLES[group]
            for x, y, z in positions:  # template-relative feet positions, used as-is (grade_y is informational)
                pts.append({'marker': group, 'x': x, 'y': y, 'z': z, 'facing': 'south',
                            'rank': rank, 'role': npc_role, 'name': name})
        done.append(write(d['template'], 'air', pts))
    for n, c in done:
        print(n, c)


if __name__ == '__main__':
    main()
