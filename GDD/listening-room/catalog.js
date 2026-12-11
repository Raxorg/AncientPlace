const passTwo = [
  {
    "group": "Workshop",
    "id": "pickaxe",
    "label": "Equip pickaxe",
    "count": 1,
    "d": 0.41,
    "gain": 0.78,
    "priority": "local",
    "trigger": "Successful pickaxe drop on any valid worker or creature."
  },
  {
    "group": "Workshop",
    "id": "mine",
    "label": "Crystal strike",
    "count": 3,
    "d": 0.52,
    "gain": 0.2,
    "priority": "background",
    "trigger": "Nearby active worker. Sample visible swings sparingly, never on every income tick."
  },
  {
    "group": "Workshop",
    "id": "build",
    "label": "Building placed",
    "count": 2,
    "d": 0.51,
    "gain": 0.74,
    "priority": "local",
    "trigger": "Successful plot placement. Replaces the card thump."
  },
  {
    "group": "Workshop",
    "id": "demolish",
    "label": "Demolition",
    "count": 1,
    "d": 0.87,
    "gain": 0.76,
    "priority": "local",
    "trigger": "Once after a confirmed demolition."
  },
  {
    "group": "Travellers",
    "id": "horse",
    "label": "Horse canter",
    "count": 3,
    "d": 0.48,
    "gain": 0.23,
    "priority": "background",
    "trigger": "One stride group during sustained motion, at least 1.1 s apart."
  },
  {
    "group": "Travellers",
    "id": "stag",
    "label": "Stag bound",
    "count": 2,
    "d": 0.41,
    "gain": 0.19,
    "priority": "background",
    "trigger": "Only during fast road movement, at least 1.4 s apart."
  },
  {
    "group": "Travellers",
    "id": "spider",
    "label": "Spider skitter",
    "count": 3,
    "d": 0.39,
    "gain": 0.15,
    "priority": "background",
    "trigger": "Short scuttles while moving. Leave at least 2 s between groups."
  },
  {
    "group": "Travellers",
    "id": "dragon-wing",
    "label": "Dragon wingbeat",
    "count": 2,
    "d": 0.85,
    "gain": 0.24,
    "priority": "background",
    "trigger": "One downstroke near camera, at least 2.4 s apart."
  },
  {
    "group": "Travellers",
    "id": "airship",
    "label": "Airship flyby",
    "count": 2,
    "d": 1.04,
    "gain": 0.19,
    "priority": "background",
    "trigger": "Passing the camera. Avoid a persistent motor loop."
  },
  {
    "group": "A dragon at work",
    "id": "grumble",
    "label": "I · Mild objection",
    "count": 1,
    "d": 0.67,
    "gain": 0.36,
    "priority": "feature",
    "trigger": "First failed frustration roll. Delay until the deal has cleared."
  },
  {
    "group": "A dragon at work",
    "id": "protest",
    "label": "II · Formal complaint",
    "count": 1,
    "d": 0.95,
    "gain": 0.4,
    "priority": "feature",
    "trigger": "Second failed roll. One complaint per cycle across all dragons."
  },
  {
    "group": "A dragon at work",
    "id": "tantrum",
    "label": "III · I quit",
    "count": 1,
    "d": 1.33,
    "gain": 0.43,
    "priority": "feature",
    "trigger": "Later failed rolls, occasionally. Leave space for chest waves."
  },
  {
    "group": "A dragon at work",
    "id": "incident",
    "label": "Seppuku · spring pops loose",
    "count": 1,
    "d": 1.16,
    "gain": 0.51,
    "priority": "feature",
    "trigger": "Comic incident without a first discovery. Never stack with discovery.wav."
  },
  {
    "group": "Battlefield",
    "id": "melee",
    "label": "Light hit",
    "count": 3,
    "d": 0.184,
    "gain": 0.18,
    "priority": "detail",
    "trigger": "Nonlethal close hit. Replace generic impact for this event."
  },
  {
    "group": "Battlefield",
    "id": "heavy",
    "label": "Heavy hit",
    "count": 3,
    "d": 0.324,
    "gain": 0.25,
    "priority": "detail",
    "trigger": "Nonlethal heavy creature hit."
  },
  {
    "group": "Battlefield",
    "id": "vanish",
    "label": "Combat death",
    "count": 3,
    "d": 0.426,
    "gain": 0.235,
    "priority": "detail",
    "trigger": "One per resolved kill instead of a hit. Prefer over nonlethal detail."
  },
  {
    "group": "Battlefield",
    "id": "tower",
    "label": "Tower release",
    "count": 2,
    "d": 0.28,
    "gain": 0.21,
    "priority": "background",
    "trigger": "Tower launch only. Share the ranged cooldown."
  },
  {
    "group": "Battlefield",
    "id": "sentinel",
    "label": "Sentinel release",
    "count": 2,
    "d": 0.36,
    "gain": 0.235,
    "priority": "background",
    "trigger": "Sentinel launch only. Share the ranged cooldown."
  },
  {
    "group": "Battlefield",
    "id": "vent",
    "label": "Airship release",
    "count": 2,
    "d": 0.446,
    "gain": 0.244,
    "priority": "background",
    "trigger": "Airship launch. Distinct from the engine flyby."
  },
  {
    "group": "Battlefield",
    "id": "projectile",
    "label": "Ranged hit",
    "count": 2,
    "d": 0.245,
    "gain": 0.19,
    "priority": "detail",
    "trigger": "On resolved nonlethal projectile arrival. Skip expired targets."
  },
  {
    "group": "Battlefield",
    "id": "wall",
    "label": "Wall damage",
    "count": 2,
    "d": 0.59,
    "gain": 0.34,
    "priority": "feature",
    "trigger": "Resolved structural damage. Coalesce same-wall hits in a short window."
  },
  {
    "group": "Battlefield",
    "id": "collapse",
    "label": "Castle falls",
    "count": 1,
    "d": 1.97,
    "gain": 0.55,
    "priority": "feature",
    "trigger": "Once per fallen faction. Prefer over wall hits. Duck the tail under results."
  },
  {
    "group": "Camp",
    "id": "ignite",
    "label": "Camp lit",
    "count": 1,
    "d": 0.788,
    "gain": 0.64,
    "priority": "local",
    "trigger": "Successful Camp placement instead of ordinary placement."
  },
  {
    "group": "Camp",
    "id": "heal",
    "label": "Healing spark",
    "count": 1,
    "d": 0.566,
    "gain": 0.155,
    "priority": "background",
    "trigger": "First effective heal in a cluster. Avoid a sound per troop or per second."
  },
  {
    "group": "Camp",
    "id": "embers",
    "label": "Camp goes out",
    "count": 1,
    "d": 0.725,
    "gain": 0.24,
    "priority": "background",
    "trigger": "Once at expiration near the camera."
  },
  {
    "group": "Hand & selection",
    "id": "pickup",
    "label": "Lift card",
    "count": 1,
    "d": 0.14,
    "gain": 0.48,
    "priority": "local",
    "trigger": "Start drag once. Avoid hover repeats."
  },
  {
    "group": "Hand & selection",
    "id": "return",
    "label": "Card returns",
    "count": 1,
    "d": 0.221,
    "gain": 0.5,
    "priority": "local",
    "trigger": "Cancelled drag with a surviving slot. Do not use after a discarded old hand."
  },
  {
    "group": "Hand & selection",
    "id": "blocked",
    "label": "Invalid placement",
    "count": 1,
    "d": 0.222,
    "gain": 0.63,
    "priority": "local",
    "trigger": "Housing, site, target or clearance refusal. Keep existing gold and slot cues."
  },
  {
    "group": "Hand & selection",
    "id": "select",
    "label": "Select building",
    "count": 1,
    "d": 0.158,
    "gain": 0.43,
    "priority": "local",
    "trigger": "Deliberate selection change only."
  }
]
