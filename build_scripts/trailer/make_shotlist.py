import json, os
def C(cx,cy,w): return {"cx":cx,"cy":cy,"w":w}
def ramp(*pts): return [[a,b] for a,b in pts]
def hero_ramp(release=0.0,slow=0.35,lead=0.8,hold=0.75,out=0.3):
    """Speed ramp: normal speed into the release, drop to `slow`, hold, ramp back up."""
    return ramp((release-lead,1.0),(release,1.0),(release+0.15,slow),(release+0.15+hold,slow),(release+0.15+hold+out,1.0))
def shot(take,i,o,crop=None,end=None,snd=(),speed=None,sec=None,row=None,ramp=None,grade=None,flash_out=None):
    d={"take":take,"in":i,"out":o}
    if crop: d["crop"]=C(*crop)
    if end: d["crop_end"]=C(*end)
    if speed: d["speed"]=speed
    d["sounds"]=[{"file":f,"at":max(a,i),"gain_db":g} for f,a,g in snd]  # a cue never starts before the cut
    if ramp: d["ramp"]=ramp          # v3: [[t_rel_release, speed], ...] replaces "speed"
    if grade: d["grade"]=grade       # v3: fire|water|earth|air|story|avatar
    if flash_out: d["flash_out"]=flash_out  # v3: white flash fading out over the next item
    if sec: d["section"]=sec
    if row: d["review_row"]=row
    return d
F,W,E,A="#ff5a1f","#3aa0ff","#c8962a","#f2c14e"
shots=[
 # cold open
 shot("lightning/primary_full",-0.7,0.9,(.33,.56,.62),(.38,.56,.5),[("fire/lightning_charge",-0.7,-6),("fire/lightning_strike",0,-1)],0.55,"COLD OPEN","fire.md lightning"),
 {"card":"title","text":"Avatar: Bending Arts","sub":"Master the four elements","dur":3.2},
 {"card":"section","text":"FIRE","dur":1.2,"accent":F},
 shot("fire_stream/primary_full",-0.1,1.8,(.5,.56,.8),(.52,.56,.62),[("fire/fire_stream_release",0,-2),("fire/fire_stream_roar",0.2,-6)],None,"FIRE","fire.md fire_stream"),
 shot("fireball_barrage/primary_tap",0.1,1.4,(.45,.55,.85),(.5,.55,.75),[("fire/fireball_barrage_volley",0.1,-2)],None,"FIRE","fire.md fireball_barrage"),
 shot("blazing_ring/primary_tap",0.35,1.5,(.24,.6,.5),(.3,.6,.62),[("fire/blazing_ring_sweep",-0.1,-2)],0.8,"FIRE","fire.md blazing_ring"),
 shot("fire_breathing/modifier_tap",0.15,1.4,(.33,.62,.55),(.33,.6,.5),[("fire/fire_breathing_wall",0,-2)],None,"FIRE","fire.md fire_breathing_wall"),
 shot("fire_whip/primary_full",0.35,1.0,(.3,.48,.62),None,[("fire/fire_stream_release",0.4,-4)],0.8,"FIRE","fire.md fire_whip"),
 shot("jet_propulsion/primary_tap",0.05,1.1,(.45,.55,.85),None,[("fire/jet_propulsion_launch",0,-2),("fire/jet_propulsion_thrust",0.3,-8)],None,"FIRE","fire.md jet_propulsion"),
 {"card":"section","text":"WATER","dur":1.2,"accent":W},
 shot("water_whip/primary_full",-0.2,0.9,(.33,.55,.6),None,[("water/water_whip_windup",-0.4,-6),("water/whip",0,-2),("water/water_whip_impact",0.4,-4)],None,"WATER","water.md water_whip"),
 shot("water_cloak/modifier_tap",-0.1,1.5,(.28,.55,.55),(.3,.55,.65),[("water/water_cloak_release",0,-2)],None,"WATER","water.md water_cloak_octopus"),
 shot("ice_prison/shift_tap",0.2,1.6,(.42,.55,.7),(.45,.55,.6),[("water/ice_prison_release",0,-2),("water/ice_freeze",0.3,-5)],None,"WATER","water.md ice_prison_line"),
 shot("water_spout/shift_tap",0.75,2.2,(.28,.6,.55),(.28,.6,.48),[("water/water_spout_release",0,-3)],None,"WATER","water.md water_spout_maelstrom"),
 shot("water_spout/primary_full",1.0,2.9,(.3,.46,.85),(.3,.46,.75),[("water/water_spout_impact",1.0,-6)],None,"WATER","water.md water_spout"),
 shot("water_shield/modifier_tap",0.75,1.9,(.42,.55,.62),(.45,.55,.55),[("water/ice_freeze",0.2,-3)],None,"WATER","water.md water_shield_ice_wall"),
 {"card":"section","text":"EARTH","dur":1.2,"accent":E},
 shot("earth_wall/primary_full",0.1,1.5,(.5,.5,.72),(.5,.5,.6),[("earth/earth.earth_wall.release",0,-1)],None,"EARTH","earth.md earth_wall"),
 shot("rock_column/primary_tap",0.35,1.4,(.45,.5,.85),None,[("earth/earth.rock_column.release",0,-1),("earth/earth.rock_column.impact",0.4,-4)],None,"EARTH","earth.md rock_column"),
 shot("earthquake_stomp/primary_full",0.45,1.8,(.42,.6,.75),(.45,.6,.62),[("earth/earth.earthquake_stomp.release",0.45,-2),("earth/earth.earthquake_stomp.impact",0.8,-1)],None,"EARTH","earth.md earthquake_stomp"),
 shot("metalbending/primary_full",-0.5,0.9,(.36,.55,.6),None,[("earth/earth.metalbending.release",0,-2),("earth/earth.metalbending.impact",0.5,-4)],None,"EARTH","earth.md metalbending"),
 shot("earth_wave/modifier_tap",0.25,1.6,(.4,.55,.8),(.45,.55,.7),[("earth/earth.earth_wave.release",0.25,-2),("earth/earth.earth_wave.impact",0.8,-2)],None,"EARTH","earth.md earth_wave_outward_surge"),
 shot("lavabending/primary_full",0.45,2.6,(.45,.5,.95),(.5,.48,.85),[("earth/earth.lavabending.impact",0.55,-1),("earth/earth.lavabending.loop",0.9,-8)],None,"EARTH","earth.md lavabending (lava column)"),
 shot("sand_spout/primary_full",0.3,2.2,(.45,.45,.75),(.45,.42,.6),[("earth/earth.sand_spout.release",0.3,-3),("earth/earth.sand_spout.loop",0.6,-9)],None,"EARTH","earth.md sand_spout"),
 {"card":"section","text":"AIR","dur":1.2,"accent":A},
 shot("air_blast/primary_full",0.25,1.0,(.33,.55,.6),None,[("air/air_blast_release",0.3,-1)],None,"AIR","air.md air_blast"),
 shot("air_scooter/primary_tap",0.2,1.6,(.35,.55,.7),None,[("air/air_scooter_start",0.2,-2),("air/air_scooter_loop",0.6,-8)],None,"AIR","air.md air_scooter"),
 shot("air_spout/primary_full",0.8,2.7,(.48,.42,.6),(.48,.38,.5),[("air/air_spout_start",0.8,-2),("air/air_spout_loop",1.0,-9)],None,"AIR","air.md air_spout"),
 shot("air_ball/primary_full",0.4,1.2,(.4,.55,.6),None,[("air/air_blast_release",0.4,-3)],None,"AIR","air.md air_ball"),
 shot("directed_funnel/primary_full",0.45,1.7,(.4,.55,.6),None,[("air/tornado_windup",0.3,-5)],None,"AIR","air.md directed_funnel"),
 shot("tornado/primary_tap",0.6,2.5,(.5,.5,1.0),None,[("air/tornado_loop",0.6,-3)],None,"AIR","air.md tornado"),
 shot("gear_air/primary_glider",-5.5,-3.9,(.58,.4,.5),(.62,.4,.45),[("air/glider_snap_open",-5.5,-3),("air/glider_flight_loop",-5.4,-9)],None,"AIR","world.md Airbender staff / glider"),
 {"card":"section","text":"THE WORLD","dur":1.3,"accent":"#d8d2c0"},
 shot("scene_trailer_view_omashu/primary_tap",-0.6,1.4,(.5,.5,1.0),(.5,.48,.86),[],None,"WORLD","world.md Omashu"),
 shot("scene_trailer_view_omashu_close/primary_tap",-0.6,1.0,(.5,.55,.9),(.5,.5,1.0),[],None,"WORLD","world.md Omashu"),
 shot("scene_trailer_view_summit_temple_close/primary_tap",-0.6,1.6,(.5,.5,1.0),(.5,.45,.9),[],None,"WORLD","world.md Summit Air Temple"),
 shot("scene_trailer_view_caldera_town/primary_tap",-0.6,1.4,(.5,.5,0.9),(.5,.52,1.0),[],None,"WORLD","world.md Caldera Town"),
 shot("scene_trailer_view_earth_rumble/primary_tap",-0.6,1.2,(.5,.5,1.0),(.52,.5,.88),[],None,"WORLD","world.md Earth Rumble arena"),
 shot("scene_water_view_agna_qela/primary_tap",-0.6,1.4,(.5,.5,1.0),(.5,.45,.88),[],None,"WORLD","world.md Agna Qel'a"),
 shot("creature_flying_bison/primary_ride",-15.4,-13.0,(.4,.5,.6),(.48,.47,.5),[("creatures/flying_bison/ambient",-15.3,-4)],None,"WORLD","world.md Flying bison: look and ridden flight"),
 shot("scene_npc_teach/primary_tap",2.1,3.4,(.58,.45,.5),None,[("fire/fire_stream_release",2.3,-6)],None,"WORLD","world.md Teaching"),
 shot("scene_npc_fight_water/primary_tap",0.9,2.8,(.3,.5,.7),None,[("water/whip",1.3,-3)],None,"WORLD","world.md Water Tribe bender fight"),
 shot("scene_npc_fight/primary_tap",2.1,3.4,(.4,.5,.75),None,[("fire/fire_stream_release",2.3,-3)],None,"WORLD","world.md Fire Nation bender fight"),
 shot("scene_avatar_state/primary_tap",0.1,3.0,(.2,.58,.5),(.2,.58,.38),[],0.65,"FINALE","world.md Avatar State"),
 {"card":"end","text":"Avatar: Bending Arts","sub":"Forge 1.20.1","dur":4.5},
]
def at(key):
    for i,s in enumerate(shots):
        if s.get('text')==key or s.get('take')==key: return i
    raise KeyError(key)
def ws(k): return {"file":"whoosh","at_shot":at(k),"offset":-0.3,"gain_db":-8}
stingers=[{"file":"drum_hit","at_shot":0,"offset":1.2,"gain_db":-4},
 {"file":"riser","at_shot":1,"offset":-2.6,"gain_db":-10},
 ws("FIRE"),ws("WATER"),ws("EARTH"),ws("AIR"),ws("THE WORLD"),
 {"file":"riser","at_shot":at("scene_avatar_state/primary_tap"),"offset":-3.0,"gain_db":-9},
 {"file":"boom_end","at_shot":at("scene_avatar_state/primary_tap"),"offset":0.6,"gain_db":-3},
 {"file":"drum_hit","at_shot":len(shots)-1,"offset":0.0,"gain_db":-5}]
for i,s in enumerate(shots): pass
# v3 top-level extras (absent in the v2 list): EXTRA.update(letterbox=2.39, music=[...], mute=[[a,b]])
EXTRA={}
json.dump({"fps":30,"grade":True,"ambience_db":-30,"stingers":stingers,**EXTRA,"shots":shots},open(os.path.join(os.path.dirname(os.path.abspath(__file__)),'shotlist.json'),'w'),indent=1)
tot=sum(s.get('dur',0) if 'card' in s else (s['out']-s['in'])/(s.get('speed') or 1) for s in shots); print('total',round(tot,1))
