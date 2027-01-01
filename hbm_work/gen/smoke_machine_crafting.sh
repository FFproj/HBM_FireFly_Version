#!/usr/bin/env bash
# 946: anvil construction / crafting-table / assembly machine recipes resolve with the
# expected results and counts (server-side recipe manager check, no GUI).
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/machine-crafting-$STAMP.log"
RCON_OUT="$LOG_DIR/machine-crafting-$STAMP.rcon.txt"
UNIVERSE="$RUN/machine-crafting-universe"
RCON_PORT="${RCON_PORT:-25740}"
RCON_PASS="${RCON_PASS:-hbmcraft}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"
PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.crafting-bak"
[ -f "$PROPS" ] && cp "$PROPS" "$PROPS_BAK" || : > "$PROPS"
restore_props() { if [ -f "$PROPS_BAK" ]; then mv "$PROPS_BAK" "$PROPS"; else rm -f "$PROPS"; fi; }
set_prop() { local k="$1" v="$2"; if grep -q "^${k}=" "$PROPS" 2>/dev/null; then sed -i "s/^${k}=.*/${k}=${v}/" "$PROPS"; else printf '%s=%s\n' "$k" "$v" >> "$PROPS"; fi; }
set_prop enable-rcon true; set_prop rcon.port "$RCON_PORT"; set_prop rcon.password "$RCON_PASS"
set_prop online-mode false; set_prop enable-query false; set_prop level-type minecraft:flat
set_prop generate-structures false; set_prop spawn-protection 0; set_prop difficulty peaceful
[ -f "$RUN/eula.txt" ] || printf 'eula=true\n' > "$RUN/eula.txt"
GRADLE_PID=""
cleanup() { if [ -n "$GRADLE_PID" ]; then node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "stop" >/dev/null 2>&1 || true; sleep 5; kill "$GRADLE_PID" 2>/dev/null || true; fi; restore_props; }
trap cleanup EXIT
get() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$1"; }

( cd "$MACH" && ./gradlew runServer --offline ${GRADLE_EXTRA_ARGS:-} --args="--universe machine-crafting-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3

FAIL=0
check() { local label="$1" pattern="$2" text="$3"; if echo "$text" | grep -qE "$pattern"; then echo "  PASS $label"; else echo "  FAIL $label: $text"; FAIL=1; fi; }
check_recipe() {
  local id="$1" item="$2" count="$3" out
  out=$(get "hbm radar recipe $id" | tee -a "$RCON_OUT")
  check "recipe $id = $item x$count" "result=$item count=$count" "$out"
}
# Fluid-only recipes have no result item; existence is enough (an unknown id prints "recipe missing").
check_recipe_exists() {
  local id="$1" out
  out=$(get "hbm radar recipe $id" | tee -a "$RCON_OUT")
  if echo "$out" | grep -q "recipe missing"; then
    echo "  FAIL exists $id: $out"; FAIL=1
  else
    echo "  PASS exists $id"
  fi
}
# Blocks without recipes (decoration) are checked by placing them at a fixed air spot.
check_block() {
  local id="$1" out
  out=$(get "setblock 0 100 0 $id" | tee -a "$RCON_OUT")
  if echo "$out" | grep -q "Changed the block"; then
    echo "  PASS block $id"
  else
    echo "  FAIL block $id: $out"; FAIL=1
  fi
}

# L13: meteor entity (command-driven; the natural-strike scheduler is not ported yet).
METEOR_SPAWN=$(get "hbm meteor 0 0" | tee -a "$RCON_OUT")
echo "  meteor spawn: $METEOR_SPAWN"
check "meteor entity spawned" "Test passed" \
    "$(get 'execute if entity @e[type=hbm1201machine:meteor]')"
sleep 6
check "meteor impacted" "Test passed" \
    "$(get 'execute unless entity @e[type=hbm1201machine:meteor]')"

# Anvil construction: machine, tier gate data, material, stamp, recycle.
check_recipe "hbm1201machine:anvil_construction/machine_blast_furnace" "hbm1201machine:machine_blast_furnace" 1
check_recipe "hbm1201machine:anvil_construction/machine_rotary_furnace" "hbm1201machine:machine_rotary_furnace" 1
check_recipe "hbm1201machine:anvil_construction/plate_desh_craft" "hbm1201resource:plate_desh" 4
check_recipe "hbm1201machine:anvil_construction/stamp_iron_to_plate" "hbm1201resource:stamp_iron_plate" 1
check_recipe "hbm1201machine:anvil_construction/recycle_deco_titanium" "hbm1201resource:ingot_titanium" 1

# Crafting-table machines and storage.
check_recipe "hbm1201machine:crafting_machines/machine_press" "hbm1201machine:machine_press" 1
check_recipe "hbm1201machine:crafting_machines/machine_autocrafter" "hbm1201machine:machine_autocrafter" 1
check_recipe "hbm1201machine:crafting_machines/machine_mixer" "hbm1201machine:machine_mixer" 1
check_recipe "hbm1201machine:crafting_machines/machine_tape_drive" "hbm1201machine:machine_tape_drive" 1
check_recipe "hbm1201machine:crafting_storage/crate_iron" "hbm1201machine:crate_iron" 1
check_recipe "hbm1201machine:crafting_storage/barrel_steel" "hbm1201machine:barrel_steel" 1
check_recipe "hbm1201machine:crafting_storage/barrel_tcalloy" "hbm1201machine:barrel_tcalloy" 1

# I14: steel tank intermediate and the machines it unlocks.
check_recipe "hbm1201machine:crafting_materials/tank_steel" "hbm1201resource:tank_steel" 2
check_recipe "hbm1201machine:crafting_machines/machine_storage_drum" "hbm1201machine:machine_storage_drum" 1
check_recipe "hbm1201machine:crafting_machines/machine_drain" "hbm1201machine:machine_drain" 1
check_recipe "hbm1201machine:crafting_machines/machine_intake" "hbm1201machine:machine_intake" 1

# Assembly machine recipes (energy / processing / mining).
check_recipe "hbm1201machine:assembly_machines/ass_diesel_generator" "hbm1201machine:machine_diesel" 1
check_recipe "hbm1201machine:assembly_machines/ass_shredder" "hbm1201machine:machine_shredder" 1
check_recipe "hbm1201machine:assembly_machines/ass_refinery" "hbm1201machine:machine_refinery" 1
check_recipe "hbm1201machine:assembly_machines/ass_purex" "hbm1201machine:machine_purex" 1
check_recipe "hbm1201machine:assembly_machines/ass_silex" "hbm1201machine:machine_silex" 1
check_recipe "hbm1201machine:assembly_machines/ass_pumpjack" "hbm1201machine:machine_pumpjack" 1

# I15: centrifuge element intermediate and the centrifuge chain.
check_recipe "hbm1201machine:assembly_machines/ass_centrifuge_element" "hbm1201resource:centrifuge_element" 1
check_recipe "hbm1201machine:assembly_machines/ass_centrifuge" "hbm1201machine:machine_centrifuge" 1
check_recipe "hbm1201machine:assembly_machines/ass_gascent" "hbm1201machine:machine_gascent" 1

# I16: graphite electrode and the electrolyser / arc welder chain.
check_recipe "hbm1201machine:crafting_materials/arc_electrode_graphite" "hbm1201resource:arc_electrode_graphite" 1
check_recipe "hbm1201machine:assembly_machines/ass_electrolyser" "hbm1201machine:machine_electrolyser" 1
check_recipe "hbm1201machine:assembly_machines/ass_arc_welder" "hbm1201machine:machine_arc_welder" 1

# I17: CRT display and the radar chain.
check_recipe "hbm1201machine:crafting_materials/crt_display" "hbm1201resource:crt_display" 4
check_recipe "hbm1201machine:assembly_machines/ass_radar" "hbm1201machine:machine_radar" 1
check_recipe "hbm1201machine:assembly_machines/ass_radar_large" "hbm1201machine:machine_radar_large" 1

# I18: turbine chain and the turbo machines.
check_recipe "hbm1201machine:crafting_materials/turbine_titanium" "hbm1201resource:turbine_titanium" 1
check_recipe "hbm1201machine:crafting_materials/turbine_tungsten" "hbm1201resource:turbine_tungsten" 1
check_recipe "hbm1201machine:assembly_machines/ass_turbofan" "hbm1201machine:machine_turbofan" 1
check_recipe "hbm1201machine:assembly_machines/ass_gasturbine" "hbm1201machine:machine_turbinegas" 1
check_recipe "hbm1201machine:assembly_machines/ass_iturbine" "hbm1201machine:machine_industrial_turbine" 1
check_recipe "hbm1201machine:assembly_machines/ass_leviturbine" "hbm1201machine:machine_chungus" 1

# I19: steel scaffold and the catalytic cracking tower.
check_recipe "hbm1201machine:crafting_storage/steel_scaffold_steel" "hbm1201machine:steel_scaffold_steel" 8
check_recipe "hbm1201machine:assembly_machines/ass_crackingtower" "hbm1201machine:machine_catalytic_cracker" 1

# I20: RTG chain.
check_recipe "hbm1201machine:assembly_machines/ass_thermoelement" "hbm1201resource:thermo_element" 1
check_recipe "hbm1201machine:assembly_machines/ass_rtgunit" "hbm1201resource:rtg_unit" 1
check_recipe "hbm1201machine:assembly_machines/ass_rtg" "hbm1201machine:machine_rtg_grey" 1

# I21: construction materials chain (limestone -> cement -> concrete) and its machines.
check_recipe "hbm1201machine:shredder_limestone" "hbm1201resource:powder_limestone" 4
check_recipe "hbm1201machine:crafting_materials/cement" "hbm1201resource:powder_cement" 4
check_recipe "hbm1201machine:chemical_plant/chemplant_concrete" "hbm1201resource:concrete_smooth" 16
check_recipe "hbm1201machine:crafting_machines/machine_transformer" "hbm1201machine:machine_transformer" 1
check_recipe "hbm1201machine:assembly_machines/ass_pyrooven" "hbm1201machine:machine_pyrooven" 1
check_recipe "hbm1201machine:assembly_machines/ass_fracker" "hbm1201machine:machine_fracking_tower" 1
check_recipe "hbm1201machine:assembly_machines/ass_arcfurnace" "hbm1201machine:machine_arc_furnace" 1

# I22: storage upgrades and simple devices.
check_recipe "hbm1201machine:crafting_storage/crate_tungsten" "hbm1201machine:crate_tungsten" 1
check_recipe "hbm1201machine:crafting_storage/crate_desh" "hbm1201machine:crate_desh" 1
check_recipe "hbm1201machine:assembly_machines/ass_fluidtank" "hbm1201machine:machine_fluidtank" 1
check_recipe "hbm1201machine:assembly_machines/ass_bigasstank" "hbm1201machine:machine_bigasstank" 1
check_recipe "hbm1201machine:crafting_machines/filing_cabinet" "hbm1201machine:filing_cabinet" 1
check_recipe "hbm1201machine:crafting_machines/radiorec" "hbm1201machine:radiorec" 1
check_recipe "hbm1201machine:crafting_machines/machine_detector" "hbm1201machine:machine_detector" 1
check_recipe "hbm1201machine:crafting_machines/machine_microwave" "hbm1201machine:machine_microwave" 1
check_recipe "hbm1201machine:crafting_machines/charger" "hbm1201machine:charger" 1

# I23: machine components (hydraulic piston / deuterium filter / steel sphere).
check_recipe "hbm1201machine:assembly_machines/ass_piston_hydraulic" "hbm1201resource:part_generic_piston_hydraulic" 4
check_recipe "hbm1201machine:crafting_materials/catalyst_clay" "hbm1201resource:catalyst_clay" 1
check_recipe "hbm1201machine:crafting_materials/sphere_steel" "hbm1201resource:sphere_steel" 1
check_recipe "hbm1201machine:crafting_materials/deuterium_filter" "hbm1201resource:deuterium_filter" 1
check_recipe "hbm1201machine:assembly_machines/ass_epress" "hbm1201machine:machine_epress" 1
check_recipe "hbm1201machine:assembly_machines/ass_vacuumdistill" "hbm1201machine:machine_vacuum_distill" 1
check_recipe "hbm1201machine:anvil_construction/machine_deuterium_tower" "hbm1201machine:machine_deuterium_tower" 1

# I24: heat and power devices.
check_recipe "hbm1201machine:anvil_construction/heater_oilburner" "hbm1201machine:heater_oilburner" 1
check_recipe "hbm1201machine:anvil_construction/heater_electric" "hbm1201machine:heater_electric" 1
check_recipe "hbm1201machine:anvil_construction/heater_heatex" "hbm1201machine:heater_heatex" 1
check_recipe "hbm1201machine:anvil_construction/furnace_steel" "hbm1201machine:furnace_steel" 1
check_recipe "hbm1201machine:crafting_machines/machine_solar_boiler" "hbm1201machine:machine_solar_boiler" 1
check_recipe "hbm1201machine:crafting_machines/furnace_iron" "hbm1201machine:furnace_iron" 1
check_recipe "hbm1201machine:crafting_machines/fraction_spacer" "hbm1201machine:fraction_spacer" 1
check_recipe "hbm1201machine:crafting_machines/mass_storage" "hbm1201machine:mass_storage_iron" 1
check_recipe "hbm1201machine:assembly_machines/ass_flare" "hbm1201machine:machine_flare" 1

# I25: coal filter and the industrial chimney / large tower.
check_recipe "hbm1201machine:assembly_machines/ass_filtercoal" "hbm1201resource:filter_coal" 1
check_recipe "hbm1201machine:anvil_construction/chimney_industrial" "hbm1201machine:chimney_industrial" 1
check_recipe "hbm1201machine:anvil_construction/machine_tower_large" "hbm1201machine:machine_tower_large" 1

# I26: mass storage upgrade ladder (wood / iron / desh / steel).
check_recipe "hbm1201machine:crafting_machines/mass_storage_wood" "hbm1201machine:mass_storage_wood" 1
check_recipe "hbm1201machine:crafting_machines/mass_storage_desh" "hbm1201machine:mass_storage_desh" 1
check_recipe "hbm1201machine:crafting_machines/mass_storage_steel" "hbm1201machine:mass_storage_steel" 1

# I27: chemistry / computing cluster.
check_recipe "hbm1201machine:assembly_machines/ass_chemfac" "hbm1201machine:machine_chemical_factory" 1
check_recipe "hbm1201machine:assembly_machines/ass_cyclotron" "hbm1201machine:machine_cyclotron" 1
check_recipe "hbm1201machine:assembly_machines/ass_precass" "hbm1201machine:machine_precass" 1
check_recipe "hbm1201machine:assembly_machines/ass_supercomputer" "hbm1201machine:machine_supercomputer" 1

# I28: gas mask filter chain (the items already existed, the recipes did not).
check_recipe "hbm1201nuclear:gas_mask_filter" "hbm1201nuclear:gas_mask_filter" 1
check_recipe "hbm1201nuclear:gas_mask_filter_mono" "hbm1201nuclear:gas_mask_filter_mono" 1
check_recipe "hbm1201nuclear:gas_mask_filter_combo" "hbm1201nuclear:gas_mask_filter_combo" 1

# I29: power / environment / space machines (old assembly + crafting recipes).
check_recipe "hbm1201machine:assembly_machines/ass_radiolysis" "hbm1201machine:machine_radiolysis" 1
check_recipe "hbm1201machine:assembly_machines/ass_fel" "hbm1201machine:machine_fel" 1
check_recipe "hbm1201machine:assembly_machines/ass_forcefield" "hbm1201machine:machine_forcefield" 1
check_recipe "hbm1201machine:assembly_machines/ass_satdock" "hbm1201machine:sat_dock" 1
check_recipe "hbm1201machine:crafting_machines/machine_waste_drum" "hbm1201machine:machine_waste_drum" 1
check_recipe "hbm1201machine:crafting_machines/solar_mirror" "hbm1201machine:solar_mirror" 3
check_recipe "hbm1201machine:crafting_machines/fan" "hbm1201machine:fan" 1
check_recipe "hbm1201machine:crafting_storage/barrel_antimatter" "hbm1201machine:barrel_antimatter" 1
check_recipe "hbm1201machine:crafting_machines/teleanchor" "hbm1201machine:teleanchor" 1
check_recipe "hbm1201machine:crafting_machines/field_disturber" "hbm1201machine:field_disturber" 1

# I30: missing intermediates and the machines they unlock (orbus/radgen/zirnox/teleporter...).
check_recipe "hbm1201machine:assembly_machines/ass_reactorcore" "hbm1201resource:reactor_core" 1
check_recipe "hbm1201machine:assembly_machines/ass_entanglementkit" "hbm1201resource:entanglement_kit" 1
check_recipe "hbm1201machine:crafting_materials/ring_starmetal" "hbm1201resource:ring_starmetal" 1
check_recipe "hbm1201machine:assembly_machines/ass_orbus" "hbm1201machine:machine_orbus" 1
check_recipe "hbm1201machine:assembly_machines/ass_radgen" "hbm1201machine:machine_radgen" 1
check_recipe "hbm1201machine:assembly_machines/ass_zirnox" "hbm1201machine:machine_zirnox" 1
check_recipe "hbm1201machine:crafting_machines/radiobox" "hbm1201machine:radiobox" 1
check_recipe "hbm1201machine:crafting_machines/machine_conveyor_press" "hbm1201machine:machine_conveyor_press" 1
check_recipe "hbm1201machine:assembly_machines/ass_teleporter" "hbm1201machine:machine_teleporter" 1
check_recipe "hbm1201machine:crafting_machines/furnace_brick" "hbm1201machine:machine_furnace_brick" 1
check_recipe "hbm1201machine:assembly_machines/ass_soyuzlauncher" "hbm1201machine:soyuz_launcher" 1

# I31: remaining anvil molds and the DNT anvil upgrades.
check_recipe "hbm1201machine:anvil_smithing/anvil_mold_wire" "hbm1201resource:mold_wire" 1
check_recipe "hbm1201machine:anvil_smithing/anvil_mold_wire_dense" "hbm1201resource:mold_wire_dense" 1
check_recipe "hbm1201machine:anvil_smithing/anvil_mold_ingots" "hbm1201resource:mold_ingots" 1
check_recipe "hbm1201machine:anvil_smithing/anvil_mold_plates" "hbm1201resource:mold_plates" 1
check_recipe "hbm1201machine:anvil_smithing/anvil_mold_plates_cast" "hbm1201resource:mold_plates_cast" 1
check_recipe "hbm1201machine:anvil_smithing/anvil_mold_wires_dense" "hbm1201resource:mold_wires_dense" 1
check_recipe "hbm1201machine:anvil_smithing/anvil_mold_blades" "hbm1201resource:mold_blades" 1
check_recipe "hbm1201machine:anvil_smithing/anvil_mold_stamp" "hbm1201resource:mold_stamp" 1
check_recipe "hbm1201machine:anvil_smithing/anvil_upgrade_iron_to_dnt" "hbm1201nuclear:anvil_dnt" 1
check_recipe "hbm1201machine:anvil_smithing/anvil_upgrade_lead_to_dnt" "hbm1201nuclear:anvil_dnt" 1

# I32: chemical plant production chains (polymers, acids, fuel processing, nuclear conversion).
check_recipe "hbm1201machine:chemical_plant/chemplant_polymer" "hbm1201resource:ingot_polymer" 4
check_recipe "hbm1201machine:chemical_plant/chemplant_rubber" "hbm1201resource:ingot_rubber" 2
check_recipe "hbm1201machine:chemical_plant/chemplant_pvc" "hbm1201resource:ingot_pvc" 2
check_recipe "hbm1201machine:chemical_plant/chemplant_desh" "hbm1201resource:ingot_desh" 1
check_recipe "hbm1201machine:chemical_plant/chemplant_deshcracked" "hbm1201resource:ingot_desh" 1
check_recipe "hbm1201machine:chemical_plant/chemplant_asphalt" "hbm1201machine:asphalt" 16
check_recipe "hbm1201machine:chemical_plant/chemplant_concreteasbestos" "hbm1201machine:concrete_asbestos" 16
check_recipe "hbm1201machine:chemical_plant/chemplant_schrabidate" "hbm1201resource:powder_schrabidate" 1
check_recipe "hbm1201machine:chemical_plant/chemplant_polarized" "hbm1201resource:part_generic_glass_polarized" 16
check_recipe "hbm1201machine:chemical_plant/chemplant_yellowcake" "hbm1201resource:powder_yellowcake" 1
check_recipe "hbm1201machine:chemical_plant/chemplant_uf6" "hbm1201resource:sulfur" 2
check_recipe "hbm1201machine:chemical_plant/chemplant_tarsand" "minecraft:sand" 16
check_recipe_exists "hbm1201machine:chemical_plant/chemplant_perfluoromethyl"
check_recipe_exists "hbm1201machine:chemical_plant/chemplant_cccentrifuge"
check_recipe_exists "hbm1201machine:chemical_plant/chemplant_sulfuricacid"
check_recipe_exists "hbm1201machine:chemical_plant/chemplant_nitricacid"
check_recipe_exists "hbm1201machine:chemical_plant/chemplant_coltanpain"
check_recipe_exists "hbm1201machine:chemical_plant/chemplant_puf6"
check_recipe_exists "hbm1201machine:chemical_plant/chemplant_sas3"

# I33: biomass / fuel-additive / pellet parts and the recipes they close.
check_recipe "hbm1201machine:crafting_materials/biomass_apple" "hbm1201resource:biomass" 4
check_recipe "hbm1201machine:crafting_materials/biomass_wheat" "hbm1201resource:biomass" 4
check_recipe "hbm1201machine:crafting_materials/biomass_potato" "hbm1201resource:biomass" 4
check_recipe "hbm1201machine:crafting_materials/biomass_leaves" "hbm1201resource:biomass" 4
check_recipe "hbm1201machine:crystallizer/pellet_charged" "hbm1201resource:pellet_charged" 1
check_recipe "hbm1201machine:chemical_plant/chemplant_biosolidfuel" "hbm1201machine:solid_fuel" 1
check_recipe "hbm1201machine:chemical_plant/chemplant_biooilsolidfuel" "hbm1201machine:solid_fuel" 1
check_recipe "hbm1201machine:chemical_plant/chemplant_tel" "hbm1201resource:fuel_additive_antiknock" 1
check_recipe "hbm1201machine:chemical_plant/chemplant_deicer" "hbm1201resource:fuel_additive_deicer" 1
check_recipe "hbm1201machine:chemical_plant/chemplant_lightconstruction" "hbm1201resource:part_generic_plate_alclad_generic" 1
check_recipe "hbm1201machine:chemical_plant/chemplant_ducrete" "hbm1201machine:ducrete_smooth" 8
check_recipe "hbm1201machine:chemical_plant/chemplant_rustysteel" "hbm1201machine:deco_rusty_steel" 8
check_recipe_exists "hbm1201machine:chemical_plant/chemplant_biogas"
check_recipe_exists "hbm1201machine:chemical_plant/chemplant_schrabidic"

# I34: pyro oven solid fuel from every flammable product, plus biomass/coker gas routes.
for f in smear heatingoil heatingoil_vacuum reclaimed petroil naphtha naphtha_crack diesel \
         diesel_reform diesel_crack diesel_crack_reform lightoil lightoil_crack lightoil_vacuum \
         kerosene kerosene_reform sourgas reformgas syngas petroleum lpg biofuel aromatics \
         unsaturateds reformate xylene; do
  check_recipe "hbm1201machine:pyrooven/pyro_sf_$f" "hbm1201machine:solid_fuel" 1
done
check_recipe "hbm1201machine:pyrooven/pyro_biomass_to_syngas" "minecraft:charcoal" 1
check_recipe_exists "hbm1201machine:pyrooven/pyro_cokergas_to_reformgas"

# I35: hazmat cloth, the three suit tiers, fire-proximity cloth and gas masks.
check_recipe "hbm1201machine:assembly_machines/ass_hazcloth" "hbm1201resource:hazmat_cloth" 4
check_recipe "hbm1201machine:assembly_machines/ass_firecloth" "hbm1201resource:asbestos_cloth" 4
check_recipe "hbm1201machine:crafting_materials/hazmat_cloth_red" "hbm1201resource:hazmat_cloth_red" 1
check_recipe "hbm1201machine:crafting_materials/hazmat_cloth_grey" "hbm1201resource:hazmat_cloth_grey" 1
check_recipe "hbm1201machine:crafting_materials/asbestos_cloth" "hbm1201resource:asbestos_cloth" 8
check_recipe "hbm1201machine:crafting_materials/rag" "hbm1201resource:rag" 4
for suf in "" _red _grey; do
  for piece in helmet plate legs boots; do
    check_recipe "hbm1201machine:crafting_armor/hazmat_${piece}${suf}" "hbm1201nuclear:hazmat_${piece}${suf}" 1
  done
done
for piece in helmet plate legs boots; do
  check_recipe "hbm1201machine:crafting_armor/asbestos_${piece}" "hbm1201nuclear:asbestos_${piece}" 1
done
for m in gas_mask gas_mask_m65 gas_mask_mono; do
  check_recipe "hbm1201machine:crafting_armor/$m" "hbm1201nuclear:$m" 1
done

# I36: standard tool sets plus the special pickaxes and electric tools.
for mat in steel titanium cobalt cmb desh; do
  for tool in pickaxe axe shovel hoe; do
    check_recipe "hbm1201machine:crafting_tools/${mat}_${tool}" "hbm1201machine:${mat}_${tool}" 1
  done
done
check_recipe "hbm1201machine:crafting_tools/dwarven_pickaxe" "hbm1201machine:dwarven_pickaxe" 1
check_recipe "hbm1201machine:crafting_tools/smashing_hammer" "hbm1201machine:smashing_hammer" 1
for tool in pickaxe axe shovel; do
  check_recipe "hbm1201machine:crafting_tools/elec_${tool}" "hbm1201machine:elec_${tool}" 1
done

# I37: machine upgrade chain (crafting templates, soldering tier 1, precass tier 2/3).
check_recipe "hbm1201machine:crafting_upgrades/upgrade_template" "hbm1201resource:upgrade_template" 1
check_recipe "hbm1201machine:crafting_upgrades/upgrade_template_alt" "hbm1201resource:upgrade_template" 1
check_recipe "hbm1201machine:crafting_upgrades/upgrade_muffler" "hbm1201resource:upgrade_muffler" 16
for u in nullifier smelter shredder centrifuge crystallizer screm gc_speed stack_1 stack_2 stack_3 ejector_1 ejector_2 ejector_3 5g; do
  check_recipe "hbm1201machine:crafting_upgrades/upgrade_$u" "hbm1201resource:upgrade_$u" 1
done
for u in speed_1 effect_1 power_1 fortune_1 afterburn_1 radius health; do
  check_recipe "hbm1201machine:soldering/soldering_upgrade_$u" "hbm1201resource:upgrade_$u" 1
done
for pair in effect_ii:effect_2 effect_iii:effect_3 power_iii:power_3 \
            fortune_ii:fortune_2 fortune_iii:fortune_3 \
            afterburn_ii:afterburn_2 afterburn_iii:afterburn_3 \
            overdrive_i:overdrive_1 overdrive_ii:overdrive_2 overdrive_iii:overdrive_3; do
  src="${pair%%:*}"; dst="${pair##*:}"
  check_recipe "hbm1201machine:precass/precass_upgrade_$src" "hbm1201resource:upgrade_$dst" 1
done

# I38: consumables and personal-equipment parts.
check_recipe "hbm1201machine:food/can_luna" "hbm1201resource:can_luna" 1
check_recipe "hbm1201machine:food/can_redbomb" "hbm1201resource:can_redbomb" 1
check_recipe "hbm1201machine:food/tem_flakes" "hbm1201resource:tem_flakes" 1
for part in cladding_rubber cladding_lead cladding_desh servo_set servo_set_desh insert_steel insert_du insert_kevlar; do
  check_recipe "hbm1201machine:crafting_materials/$part" "hbm1201nuclear:$part" 1
done

# I39: gneiss and laboratory decoration blocks.
check_recipe "hbm1201machine:crafting_deco/gneiss_tile" "hbm1201machine:gneiss_tile" 4
check_recipe "hbm1201machine:crafting_deco/gneiss_brick" "hbm1201machine:gneiss_brick" 4
check_recipe "hbm1201machine:crafting_deco/gneiss_chiseled" "hbm1201machine:gneiss_chiseled" 1
check_recipe "hbm1201machine:crafting_deco/tile_lab" "hbm1201machine:tile_lab" 4
check_recipe "hbm1201machine:crafting_deco/tile_lab_cracked" "hbm1201machine:tile_lab_cracked" 6
check_recipe "hbm1201machine:crafting_deco/tile_lab_broken" "hbm1201machine:tile_lab_broken" 6

# I40: basalt and reinforced decoration batch.
check_recipe "hbm1201machine:smelting_basalt" "hbm1201machine:basalt_smooth" 1
check_recipe "hbm1201machine:crafting_deco/basalt_polished" "hbm1201machine:basalt_polished" 4
check_recipe "hbm1201machine:crafting_deco/basalt_brick" "hbm1201machine:basalt_brick" 4
check_recipe "hbm1201machine:crafting_deco/basalt_tiles" "hbm1201machine:basalt_tiles" 4
check_recipe "hbm1201machine:crafting_deco/reinforced_light" "hbm1201machine:reinforced_light" 1
check_recipe "hbm1201machine:crafting_deco/reinforced_lamp_off" "hbm1201machine:reinforced_lamp_off" 1
check_recipe "hbm1201machine:crafting_deco/reinforced_sand" "hbm1201machine:reinforced_sand" 4
check_recipe "hbm1201machine:crafting_deco/reinforced_laminate_pane" "hbm1201machine:reinforced_laminate_pane" 16
check_recipe "hbm1201machine:chemical_plant/chemplant_reinforced_laminate" "hbm1201machine:reinforced_laminate" 1

# I56: bismuth/security/ZR/liquidator armour and the RPA pieces.
for a in bismuth_helmet bismuth_plate bismuth_legs bismuth_boots security_helmet security_plate security_legs security_boots zirconium_legs liquidator_helmet; do
  check_recipe "hbm1201machine:crafting_armor/$a" "hbm1201nuclear:$a" 1
done
for a in helmet legs boots; do
  check_recipe "hbm1201machine:precass/precass_rpa_$a" "hbm1201nuclear:rpa_$a" 1
done

# I55: ancient scrap block and the deferred armour pieces.
check_block "hbm1201machine:ancient_scrap"
for a in fau_plate bj_legs bj_boots dns_legs dns_boots; do
  check_recipe "hbm1201machine:crafting_armor/$a" "hbm1201nuclear:$a" 1
done

# I54: power armour sets.
for m in t51 ajr ajro hev steamsuit dieselsuit envsuit; do
  for piece in helmet plate legs boots; do
    check_recipe "hbm1201machine:crafting_armor/${m}_${piece}" "hbm1201nuclear:${m}_${piece}" 1
  done
done
for piece in helmet legs boots; do
  check_recipe "hbm1201machine:crafting_armor/fau_${piece}" "hbm1201nuclear:fau_${piece}" 1
done
for piece in helmet plate; do
  check_recipe "hbm1201machine:crafting_armor/bj_${piece}" "hbm1201nuclear:bj_${piece}" 1
done
check_recipe "hbm1201machine:crafting_armor/dns_helmet" "hbm1201nuclear:dns_helmet" 1

# I53: metal armor sets.
for m in steel titanium cmb starmetal schrabidium cobalt dnt euphemium; do
  for piece in helmet plate legs boots; do
    check_recipe "hbm1201machine:crafting_armor/${m}_${piece}" "hbm1201nuclear:${m}_${piece}" 1
  done
done

# I52: goggles, mask attachments and the PAA suits.
for a in goggles ashglasses attachment_mask attachment_mask_mono hazmat_paa_helmet hazmat_paa_plate hazmat_paa_legs hazmat_paa_boots paa_plate paa_legs paa_boots; do
  check_recipe "hbm1201machine:crafting_armor/$a" "hbm1201nuclear:$a" 1
done

# I51: laboratory glassware, fuse and fluid container.
for g in pipette pipette_boron pipette_laboratory siphon chemistry_set chemistry_set_boron fuse; do
  check_recipe "hbm1201machine:crafting_tools/$g" "hbm1201resource:$g" 1
done
check_recipe "hbm1201machine:assembly_machines/ass_emptypackage" "hbm1201resource:fluid_pack_empty" 1

# I48: target designators and survey tools.
check_recipe "hbm1201machine:crafting_tools/rangefinder" "hbm1201resource:rangefinder" 1
check_recipe "hbm1201machine:crafting_tools/oil_detector" "hbm1201resource:oil_detector" 1
check_recipe "hbm1201machine:crafting_tools/survey_scanner" "hbm1201resource:survey_scanner" 1
check_recipe "hbm1201machine:crafting_tools/designator_range" "hbm1201resource:designator_range" 1
check_recipe "hbm1201machine:crafting_tools/designator_manual" "hbm1201resource:designator_manual" 1
check_recipe "hbm1201machine:crafting_tools/designator_arty_range" "hbm1201resource:designator_arty_range" 1
check_recipe "hbm1201machine:crafting_tools/digamma_diagnostic" "hbm1201resource:digamma_diagnostic" 1
check_recipe "hbm1201machine:crafting_tools/coltan_tool" "hbm1201resource:coltan_tool" 1
check_recipe "hbm1201machine:crafting_tools/mech_key" "hbm1201resource:mech_key" 1

# I47: utility item recipes.
check_recipe "hbm1201machine:crafting_tools/geiger_counter" "hbm1201nuclear:geiger_counter" 1
check_recipe "hbm1201machine:crafting_tools/dosimeter" "hbm1201nuclear:dosimeter" 1
check_recipe "hbm1201machine:crafting_tools/pollution_detector" "hbm1201nuclear:pollution_detector" 1
check_recipe "hbm1201machine:crafting_tools/ore_density_scanner" "hbm1201resource:ore_density_scanner" 1
check_recipe "hbm1201machine:crafting_tools/defuser" "hbm1201nuclear:defuser" 1
check_recipe "hbm1201machine:crafting_tools/linker" "hbm1201machine:linker" 1
check_recipe "hbm1201machine:crafting_tools/crowbar" "hbm1201machine:crowbar" 1
check_recipe "hbm1201machine:crafting_tools/blowtorch" "hbm1201machine:blowtorch" 1

# I46: deco metal blocks (anvil construction and recycling).
for m in aluminium beryllium lead red_copper steel titanium tungsten; do
  check_recipe "hbm1201machine:anvil_construction/deco_${m}_construct" "hbm1201machine:deco_${m}" 4
  check_recipe "hbm1201machine:anvil_construction/deco_${m}_recycle" "hbm1201resource:ingot_${m}" 1
done
check_recipe "hbm1201machine:anvil_construction/deco_rusty_steel_recycle" "hbm1201resource:ingot_steel" 1
check_recipe "hbm1201machine:anvil_construction/deco_asbestos_recycle" "hbm1201resource:ingot_asbestos" 1

# I45: building-block recipes for existing blocks.
for b in brick_light brick_obsidian brick_compound; do
  check_recipe "hbm1201machine:crafting_deco/$b" "hbm1201machine:$b" 4
done
check_recipe "hbm1201machine:crafting_deco/brick_asbestos" "hbm1201machine:brick_asbestos" 2
for l in steel copper gold titanium sturdy; do
  check_recipe "hbm1201machine:crafting_deco/ladder_$l" "hbm1201machine:ladder_$l" 8
done
for d in metal office bunker; do
  check_recipe "hbm1201machine:crafting_deco/door_$d" "hbm1201machine:door_$d" 1
done
check_recipe "hbm1201machine:crafting_deco/concrete_pillar" "hbm1201machine:concrete_pillar" 6
for c in white orange magenta light_blue yellow lime pink gray silver cyan purple blue brown green red black; do
  check_recipe "hbm1201machine:crafting_deco/concrete_$c" "hbm1201machine:concrete_$c" 8
done
for c in machine machine_stripe indigo purple pink hazard sand bronze; do
  check_recipe "hbm1201machine:crafting_deco/concrete_colored_$c" "hbm1201machine:concrete_colored_$c" 6
done

# I44: medicine and collectible coins.
check_recipe "hbm1201machine:food/med_ipecac" "hbm1201resource:med_ipecac" 1
check_recipe "hbm1201machine:food/med_ptsd" "hbm1201resource:med_ptsd" 1
check_recipe "hbm1201machine:food/siox" "hbm1201resource:siox" 8
check_recipe "hbm1201machine:food/plan_c" "hbm1201resource:plan_c" 1

# I41: barbed wire family (registered blocks, no recipes).
for w in barbed_wire barbed_wire_fire barbed_wire_poison barbed_wire_acid barbed_wire_wither barbed_wire_ultradeath; do
  check_block "hbm1201machine:$w"
done

# I43: brittle and glyph enargite bricks.
check_block "hbm1201machine:brick_jungle_fragile"
for i in $(seq 0 15); do check_block "hbm1201machine:brick_jungle_glyph_$i"; done

# I42: depth rock and enargite brick decoration.
for b in depth_brick depth_tiles depth_nether_brick depth_nether_tiles depth_dnt \
         brick_jungle brick_jungle_cracked brick_jungle_circle \
         brick_jungle_lava brick_jungle_ooze brick_jungle_mystic; do
  check_block "hbm1201machine:$b"
done

# L1: solid fuel family (presto logs and the balefire variants).
check_recipe "hbm1201machine:crafting_materials/solid_fuel_presto" \
    "hbm1201machine:solid_fuel_presto" 1
check_recipe "hbm1201machine:crafting_materials/solid_fuel_presto_bf" \
    "hbm1201machine:solid_fuel_presto_bf" 1
check_recipe "hbm1201machine:crafting_materials/solid_fuel_presto_triplet_bf" \
    "hbm1201machine:solid_fuel_presto_triplet_bf" 1
check_recipe "hbm1201machine:solidification_balefire" "hbm1201machine:solid_fuel_bf" 1

# L2: blast furnace top-up (magnetized tungsten / tcalloy / starmetal).
check_recipe "hbm1201machine:blast_furnace/blast_magnetized_tungsten" \
    "hbm1201resource:ingot_magnetized_tungsten" 1
check_recipe "hbm1201machine:blast_furnace/blast_tcalloy" \
    "hbm1201resource:ingot_tcalloy" 1
check_recipe "hbm1201machine:blast_furnace/blast_starmetal" \
    "hbm1201resource:ingot_starmetal" 2

# L3: legacy metal/elemental storage blocks.
for b in block_red_copper block_white_phosphorus block_red_phosphorus block_yellowcake \
         block_trinitite block_magnetized_tungsten block_dura_steel block_electrical_scrap; do
  check_block "hbm1201resource:$b"
done

# L4: gravity world blocks (obsidian gravel / moon turf / oily sand / cracked stone).
for b in gravel_obsidian moon_turf sand_dirty sand_dirty_red stone_cracked; do
  check_block "hbm1201resource:$b"
done

# L5: CMB steel tiles and tektite.
for b in cmb_brick cmb_brick_reinforced tektite; do
  check_block "hbm1201resource:$b"
done

# L6: chemical plant recipes enabled by the new moon turf / balefire items.
check_recipe_exists "hbm1201machine:chemical_plant/chemplant_helium3"
check_recipe "hbm1201machine:chemical_plant/chemplant_balefire" \
    "hbm1201resource:powder_balefire" 1

# L7: mercury bottle container and CMB scrap smelting.
check_recipe "hbm1201machine:crafting_materials/bottle_mercury" \
    "hbm1201resource:bottle_mercury" 1
check_recipe "hbm1201machine:crafting_materials/mercury_from_bottle" \
    "hbm1201resource:ingot_mercury" 8
check_recipe "hbm1201machine:smelt_combine_scrap" \
    "hbm1201resource:ingot_combine_steel" 1

# L8: algae wafer from salient (solidifier) and its food registration.
check_recipe "hbm1201machine:solidification_salient" "hbm1201resource:bio_wafer" 8

# L9: pressed briquettes (flat stamp) and their smelting to coke / charcoal.
check_recipe "hbm1201machine:press_briquette_coal" "hbm1201resource:briquette_coal" 1
check_recipe "hbm1201machine:press_briquette_lignite" "hbm1201resource:briquette_lignite" 1
check_recipe "hbm1201machine:press_briquette_wood" "hbm1201resource:briquette_wood" 1
check_recipe "hbm1201machine:smelt_briquette_coal" "hbm1201resource:coke_coal" 1
check_recipe "hbm1201machine:smelt_briquette_lignite" "hbm1201resource:coke_lignite" 1
check_recipe "hbm1201machine:smelt_briquette_wood" "minecraft:charcoal" 1

# L21 (1050/1051): unregistered recipe-gap backfill — combination, precass quantum, gascent MUD, press wires.
check_recipe "hbm1201machine:combination/combination_briquette_coal" "hbm1201resource:coke_coal" 1
check_recipe "hbm1201machine:combination/combination_briquette_lignite" "hbm1201resource:coke_lignite" 1
check_recipe "hbm1201machine:combination/combination_briquette_wood" "minecraft:charcoal" 1
check_recipe "hbm1201machine:combination/combination_lignite" "hbm1201resource:coke_lignite" 1
check_recipe "hbm1201machine:combination/combination_cryolite" "hbm1201resource:powder_aluminium" 1
check_recipe "hbm1201machine:combination/combination_oil_tar" "hbm1201resource:coke_petroleum" 1
check_recipe "hbm1201machine:precass/precass_chip_quantum" "hbm1201resource:circuit_chip_quantum" 1
check_recipe "hbm1201machine:precass/precass_controller_quantum" "hbm1201resource:circuit_controller_quantum" 1
check_recipe "hbm1201machine:gas_centrifuge/mud" "hbm1201resource:powder_lead" 1
check_recipe "hbm1201machine:press_wire_steel" "hbm1201resource:wire_steel" 8
check_recipe "hbm1201machine:press_wire_lead" "hbm1201resource:wire_lead" 8
check_recipe "hbm1201machine:press_wire_zirconium" "hbm1201resource:wire_zirconium" 8
check_recipe "hbm1201machine:press_wire_magtung" "hbm1201resource:wire_magtung" 8

# L22 (1052): already-documented but now unblocked recipes — press 2, coker 2, NT blast 7, arc welder 13.
check_recipe "hbm1201machine:press_flat_coke" "hbm1201resource:ingot_graphite" 1
check_recipe "hbm1201machine:press_flat_biomass" "hbm1201resource:biomass_compressed" 1
check_recipe_exists "hbm1201machine:coker_calcium_solution"
check_recipe_exists "hbm1201machine:coker_vitriol"
check_recipe "hbm1201machine:blast_furnace/blast_steel_dust" "hbm1201resource:ingot_steel" 2
check_recipe "hbm1201machine:blast_furnace/blast_firebrick" "hbm1201resource:ingot_firebrick" 8
check_recipe "hbm1201machine:blast_furnace/blast_firebrick_limestone" "hbm1201resource:ingot_firebrick" 8
check_recipe "hbm1201machine:blast_furnace/blast_mingrade_dust" "hbm1201resource:ingot_red_copper" 2
check_recipe "hbm1201machine:blast_furnace/blast_mingrade_ingot" "hbm1201resource:ingot_red_copper" 2
check_recipe "hbm1201machine:blast_furnace/blast_mingrade_cursed" "hbm1201resource:ingot_red_copper" 2
check_recipe "hbm1201machine:blast_furnace/blast_mingrade_ore" "hbm1201resource:ingot_red_copper" 6
check_recipe "hbm1201machine:arc_welder_part_lde_aluminium" "hbm1201resource:part_generic_low_density_element" 1
check_recipe "hbm1201machine:arc_welder_part_lde_titanium" "hbm1201resource:part_generic_low_density_element" 1
check_recipe "hbm1201machine:arc_welder_neutron_reflector" "hbm1201machine:neutron_reflector" 2
check_recipe "hbm1201machine:arc_welder_wire_dense_copper" "hbm1201resource:wire_dense_copper" 1
check_recipe "hbm1201machine:arc_welder_wire_dense_mingrade" "hbm1201resource:wire_dense_mingrade" 1
check_recipe "hbm1201machine:arc_welder_wire_dense_gold" "hbm1201resource:wire_dense_gold" 1
check_recipe "hbm1201machine:arc_welder_plate_welded_zirconium" "hbm1201resource:plate_welded_zirconium" 1
check_recipe "hbm1201machine:arc_welder_plate_welded_aluminium" "hbm1201resource:plate_welded_aluminium" 1
check_recipe "hbm1201machine:arc_welder_plate_welded_tcalloy" "hbm1201resource:plate_welded_tcalloy" 1
check_recipe "hbm1201machine:arc_welder_plate_welded_cdalloy" "hbm1201resource:plate_welded_cdalloy" 1
check_recipe "hbm1201machine:arc_welder_plate_welded_tungsten" "hbm1201resource:plate_welded_tungsten" 1
check_recipe "hbm1201machine:arc_welder_plate_welded_cmb" "hbm1201resource:plate_welded_cmb" 1
check_recipe "hbm1201machine:arc_welder_plate_welded_osmiridium" "hbm1201resource:plate_welded_osmiridium" 1

# L23 (1053): crystallizer utility/special backfill (33 recipes).
check_recipe "hbm1201machine:crystallizer/schrabidium_ore" "hbm1201resource:crystal_schrabidium" 1
check_recipe "hbm1201machine:crystallizer/calcium_cement" "hbm1201resource:powder_cement" 8
check_recipe "hbm1201machine:crystallizer/cinnabar_ore" "hbm1201resource:crystal_cinnebar" 1
check_recipe "hbm1201machine:crystallizer/nether_fire_phosphorus" "hbm1201resource:crystal_phosphorus" 1
check_recipe "hbm1201machine:crystallizer/tikite" "hbm1201resource:crystal_trixite" 1
check_recipe "hbm1201machine:crystallizer/schraranium" "hbm1201resource:crystal_schraranium" 1
check_recipe "hbm1201machine:crystallizer/sand_fiberglass" "hbm1201resource:ingot_fiberglass" 1
check_recipe "hbm1201machine:crystallizer/silicon_quartz" "minecraft:quartz" 2
check_recipe "hbm1201machine:crystallizer/redstone_block_mercury" "hbm1201resource:ingot_mercury" 1
check_recipe "hbm1201machine:crystallizer/cinnabar_crystal_mercury" "hbm1201resource:ingot_mercury" 3
check_recipe "hbm1201machine:crystallizer/borax_boron" "hbm1201resource:powder_boron_tiny" 3
check_recipe "hbm1201machine:crystallizer/coal_block_graphite" "hbm1201machine:block_graphite" 1
check_recipe "hbm1201machine:crystallizer/cobble_reinforced" "hbm1201machine:reinforced_stone" 1
check_recipe "hbm1201machine:crystallizer/gravel_obsidian_brick" "hbm1201machine:brick_obsidian" 1
check_recipe "hbm1201machine:crystallizer/rotten_flesh_leather" "minecraft:leather" 1
check_recipe "hbm1201machine:crystallizer/coal_infernal_solid_fuel" "hbm1201machine:solid_fuel" 1
check_recipe "hbm1201machine:crystallizer/gneiss_lithium" "hbm1201resource:powder_lithium" 1
check_recipe "hbm1201machine:crystallizer/bonemeal_slime" "minecraft:slime_ball" 4
check_recipe "hbm1201machine:crystallizer/bone_slime" "minecraft:slime_ball" 16
check_recipe "hbm1201machine:crystallizer/scrap_oil_arsenic" "hbm1201resource:nugget_arsenic" 1
check_recipe "hbm1201machine:crystallizer/fullerene_cft" "hbm1201resource:ingot_cft" 1
check_recipe "hbm1201machine:crystallizer/diamond_dust" "minecraft:diamond" 1
check_recipe "hbm1201machine:crystallizer/emerald_dust" "minecraft:emerald" 1
check_recipe "hbm1201machine:crystallizer/lapis_dust" "minecraft:lapis_lazuli" 1
check_recipe "hbm1201machine:crystallizer/semtex" "hbm1201resource:ingot_semtex" 1
check_recipe "hbm1201machine:crystallizer/desh" "hbm1201resource:ingot_desh" 1
check_recipe "hbm1201machine:crystallizer/meteorite_fragment" "hbm1201resource:fragment_meteorite" 1
check_recipe "hbm1201machine:crystallizer/cadmium_rubber" "hbm1201resource:ingot_rubber" 16
check_recipe "hbm1201machine:crystallizer/latex_rubber" "hbm1201resource:ingot_rubber" 1
check_recipe "hbm1201machine:crystallizer/impure_osmiridium" "hbm1201resource:crystal_osmiridium" 1
check_recipe "hbm1201machine:crystallizer/sand_clay" "minecraft:clay" 1
check_recipe "hbm1201machine:crystallizer/pill_red" "hbm1201resource:pill_red" 1
check_recipe "hbm1201machine:crystallizer/moon_turf" "hbm1201resource:chunk_ore_moonstone" 1

# L24 (1054): centrifuge non-ore / crystal backfill (36 recipes).
check_recipe "hbm1201machine:centrifuge/chunk_ore_rare" "hbm1201resource:powder_cobalt_tiny" 2
check_recipe "hbm1201machine:centrifuge/aluminium_ore" "hbm1201resource:chunk_ore_cryolite" 2
check_recipe "hbm1201machine:centrifuge/schrabidium_ore" "hbm1201resource:powder_schrabidium" 1
check_recipe "hbm1201machine:centrifuge/ore_tikite" "hbm1201resource:powder_plutonium" 2
check_recipe "hbm1201machine:centrifuge/euphemium_cluster" "hbm1201resource:nugget_euphemium" 7
check_recipe "hbm1201machine:centrifuge/ore_nether_fire" "minecraft:blaze_powder" 2
check_recipe "hbm1201machine:centrifuge/powder_tektite" "hbm1201resource:powder_meteorite_tiny" 1
check_recipe "hbm1201machine:centrifuge/block_slag" "minecraft:gravel" 1
check_recipe "hbm1201machine:centrifuge/powder_ash_coal" "hbm1201resource:powder_coal_tiny" 2
check_recipe "hbm1201machine:centrifuge/blaze_rod" "minecraft:blaze_powder" 1
check_recipe "hbm1201machine:centrifuge/crystal_coal" "hbm1201resource:powder_coal" 3
check_recipe "hbm1201machine:centrifuge/crystal_iron" "hbm1201resource:powder_iron" 2
check_recipe "hbm1201machine:centrifuge/crystal_gold" "hbm1201resource:powder_gold" 2
check_recipe "hbm1201machine:centrifuge/crystal_redstone" "minecraft:redstone" 3
check_recipe "hbm1201machine:centrifuge/crystal_lapis" "hbm1201resource:powder_lapis" 4
check_recipe "hbm1201machine:centrifuge/crystal_diamond" "hbm1201resource:powder_diamond" 1
check_recipe "hbm1201machine:centrifuge/crystal_uranium" "hbm1201resource:powder_uranium" 2
check_recipe "hbm1201machine:centrifuge/crystal_thorium" "hbm1201resource:powder_thorium" 2
check_recipe "hbm1201machine:centrifuge/crystal_plutonium" "hbm1201resource:powder_plutonium" 2
check_recipe "hbm1201machine:centrifuge/crystal_titanium" "hbm1201resource:powder_titanium" 2
check_recipe "hbm1201machine:centrifuge/crystal_sulfur" "hbm1201resource:sulfur" 4
check_recipe "hbm1201machine:centrifuge/crystal_niter" "hbm1201resource:niter" 3
check_recipe "hbm1201machine:centrifuge/crystal_copper" "hbm1201resource:powder_copper" 2
check_recipe "hbm1201machine:centrifuge/crystal_tungsten" "hbm1201resource:powder_tungsten" 2
check_recipe "hbm1201machine:centrifuge/crystal_aluminium" "hbm1201resource:chunk_ore_cryolite" 3
check_recipe "hbm1201machine:centrifuge/crystal_fluorite" "hbm1201resource:fluorite" 4
check_recipe "hbm1201machine:centrifuge/crystal_beryllium" "hbm1201resource:powder_beryllium" 2
check_recipe "hbm1201machine:centrifuge/crystal_lead" "hbm1201resource:powder_lead" 2
check_recipe "hbm1201machine:centrifuge/crystal_schraranium" "hbm1201resource:nugget_schrabidium" 2
check_recipe "hbm1201machine:centrifuge/crystal_schrabidium" "hbm1201resource:powder_schrabidium" 2
check_recipe "hbm1201machine:centrifuge/crystal_rare" "hbm1201resource:powder_desh_mix" 1
check_recipe "hbm1201machine:centrifuge/crystal_phosphorus" "hbm1201resource:powder_fire" 3
check_recipe "hbm1201machine:centrifuge/crystal_trixite" "hbm1201resource:powder_plutonium" 2
check_recipe "hbm1201machine:centrifuge/crystal_lithium" "hbm1201resource:powder_lithium" 2
check_recipe "hbm1201machine:centrifuge/crystal_starmetal" "hbm1201resource:powder_dura_steel" 3
check_recipe "hbm1201machine:centrifuge/crystal_cobalt" "hbm1201resource:powder_cobalt" 2

# L25 (1055): assembly-machine item/part/door/drill/piston/PA backfill (46 recipes).
check_recipe "hbm1201machine:assembly_plate_mixed" "hbm1201resource:plate_mixed" 4
check_recipe "hbm1201machine:assembly_plate_dalekanium" "hbm1201resource:plate_dalekanium" 1
check_recipe "hbm1201machine:assembly_flashdrive" "hbm1201machine:drive_flash_empty" 1
check_recipe "hbm1201machine:assembly_diskdrive" "hbm1201machine:drive_disk_empty" 1
check_recipe "hbm1201machine:assembly_part_beryllium" "hbm1201machine:part_beryllium" 8
check_recipe "hbm1201machine:assembly_part_carbon" "hbm1201machine:part_carbon" 8
check_recipe "hbm1201machine:assembly_part_copper" "hbm1201machine:part_copper" 8
check_recipe "hbm1201machine:assembly_part_plutonium" "hbm1201machine:part_plutonium" 8
check_recipe "hbm1201machine:assembly_seal_frame" "hbm1201machine:seal_frame" 1
check_recipe "hbm1201machine:assembly_seal_controller" "hbm1201machine:seal_controller" 1
check_recipe "hbm1201machine:assembly_vitrified_barrel" "hbm1201nuclear:vitrified_barrel" 1
check_recipe "hbm1201machine:assembly_vault_door" "hbm1201machine:vault_door" 1
check_recipe "hbm1201machine:assembly_blast_door" "hbm1201machine:blast_door" 1
check_recipe "hbm1201machine:assembly_fire_door" "hbm1201machine:fire_door" 1
check_recipe "hbm1201machine:assembly_transition_seal" "hbm1201machine:transition_seal" 1
check_recipe "hbm1201machine:assembly_sliding_blast_door" "hbm1201machine:sliding_blast_door" 1
check_recipe "hbm1201machine:assembly_large_vehicle_door" "hbm1201machine:large_vehicle_door" 1
check_recipe "hbm1201machine:assembly_water_door" "hbm1201machine:water_door" 1
check_recipe "hbm1201machine:assembly_qe_containment" "hbm1201machine:qe_containment" 1
check_recipe "hbm1201machine:assembly_qe_sliding_door" "hbm1201machine:qe_sliding_door" 1
check_recipe "hbm1201machine:assembly_round_airlock_door" "hbm1201machine:round_airlock_door" 1
check_recipe "hbm1201machine:assembly_secure_access_door" "hbm1201machine:secure_access_door" 1
check_recipe "hbm1201machine:assembly_sliding_seal_door" "hbm1201machine:sliding_seal_door" 1
check_recipe "hbm1201machine:assembly_silo_hatch" "hbm1201machine:silo_hatch" 1
check_recipe "hbm1201machine:assembly_silo_hatch_large" "hbm1201machine:silo_hatch_large" 1
check_recipe "hbm1201machine:assembly_cargo_door" "hbm1201machine:cargo_door" 1
check_recipe "hbm1201machine:assembly_drillbit_steel" "hbm1201resource:drillbit_steel" 1
check_recipe "hbm1201machine:assembly_drillbit_hss" "hbm1201resource:drillbit_hss" 1
check_recipe "hbm1201machine:assembly_drillbit_desh" "hbm1201resource:drillbit_desh" 1
check_recipe "hbm1201machine:assembly_drillbit_tcalloy" "hbm1201resource:drillbit_tcalloy" 1
check_recipe "hbm1201machine:assembly_drillbit_ferro" "hbm1201resource:drillbit_ferro" 1
check_recipe "hbm1201machine:assembly_piston_set_steel" "hbm1201resource:piston_set_steel" 1
check_recipe "hbm1201machine:assembly_piston_set_dura" "hbm1201resource:piston_set_dura" 1
check_recipe "hbm1201machine:assembly_piston_set_desh" "hbm1201resource:piston_set_desh" 1
check_recipe "hbm1201machine:assembly_piston_set_starmetal" "hbm1201resource:piston_set_starmetal" 1
check_recipe "hbm1201machine:assembly_pa_beamline" "hbm1201machine:pa_beamline" 1
check_recipe "hbm1201machine:assembly_pa_rfc" "hbm1201machine:pa_rfc" 1
check_recipe "hbm1201machine:assembly_pa_quadrupole" "hbm1201machine:pa_quadrupole" 1
check_recipe "hbm1201machine:assembly_pa_dipole" "hbm1201machine:pa_dipole" 1
check_recipe "hbm1201machine:assembly_pa_source" "hbm1201machine:pa_source" 1
check_recipe "hbm1201machine:assembly_pa_detector" "hbm1201machine:pa_detector" 1
check_recipe "hbm1201machine:assembly_pa_coil_gold" "hbm1201machine:pa_coil_gold" 1
check_recipe "hbm1201machine:assembly_pa_coil_niobium" "hbm1201machine:pa_coil_niobium" 1
check_recipe "hbm1201machine:assembly_pa_coil_bscco" "hbm1201machine:pa_coil_bscco" 1
check_recipe "hbm1201machine:assembly_pa_coil_chlorophyte" "hbm1201machine:pa_coil_chlorophyte" 1
check_recipe "hbm1201machine:assembly_exposure_chamber" "hbm1201machine:machine_exposure_chamber" 1

# L26 (1057): arc furnace solid direct recipes (10).
check_recipe "hbm1201machine:arc_furnace_flint" "hbm1201resource:nugget_silicon" 4
check_recipe "hbm1201machine:arc_furnace_quartz_gem" "hbm1201resource:nugget_silicon" 3
check_recipe "hbm1201machine:arc_furnace_quartz_dust" "hbm1201resource:nugget_silicon" 3
check_recipe "hbm1201machine:arc_furnace_quartz_block" "hbm1201resource:nugget_silicon" 12
check_recipe "hbm1201machine:arc_furnace_fiber_ingot" "hbm1201resource:nugget_silicon" 4
check_recipe "hbm1201machine:arc_furnace_fiber_block" "hbm1201resource:nugget_silicon" 40
check_recipe "hbm1201machine:arc_furnace_asbestos_ingot" "hbm1201resource:nugget_silicon" 4
check_recipe "hbm1201machine:arc_furnace_asbestos_dust" "hbm1201resource:nugget_silicon" 4
check_recipe "hbm1201machine:arc_furnace_asbestos_block" "hbm1201resource:nugget_silicon" 40
check_recipe "hbm1201machine:arc_furnace_borax_dust" "hbm1201resource:powder_boron_tiny" 3

# L27 (1058): SILEX fluid/fallout/gravel recipes (6; getResultItem is EMPTY so check existence).
check_recipe_exists "hbm1201machine:silex/death"
check_recipe_exists "hbm1201machine:silex/vitriol"
check_recipe_exists "hbm1201machine:silex/redmud"
check_recipe_exists "hbm1201machine:silex/fullerene"
check_recipe_exists "hbm1201machine:silex/fallout"
check_recipe_exists "hbm1201machine:silex/gravel"

# L28 (1059): shredder explicit defaults backfill (57 new + 2 fixes).
while read -r name item count; do
  [ -z "$name" ] && continue
  check_recipe "hbm1201machine:shredder_$name" "$item" "$count"
done <<'EOF'
quartz_stairs hbm1201resource:powder_quartz 3
quartz_slab hbm1201resource:powder_quartz 2
quartz_chiseled hbm1201resource:powder_quartz 4
quartz_pillar hbm1201resource:powder_quartz 4
ore_nether_fire hbm1201resource:powder_fire 6
packed_ice hbm1201resource:powder_ice 1
brick_light minecraft:clay_ball 4
concrete minecraft:gravel 1
concrete_smooth minecraft:gravel 1
brick_concrete minecraft:gravel 1
brick_concrete_mossy minecraft:gravel 1
brick_concrete_cracked minecraft:gravel 1
brick_concrete_broken minecraft:gravel 1
brick_obsidian hbm1201resource:gravel_obsidian 1
obsidian hbm1201resource:gravel_obsidian 1
ore_oil_empty minecraft:gravel 1
bricks minecraft:clay_ball 4
brick_stairs minecraft:clay_ball 3
flower_pot minecraft:clay_ball 3
brick minecraft:clay_ball 1
sandstone_stairs minecraft:sand 6
stone_gneiss hbm1201resource:powder_lithium_tiny 1
fragment_neodymium hbm1201resource:powder_neodymium_tiny 1
fragment_cobalt hbm1201resource:powder_cobalt_tiny 1
fragment_niobium hbm1201resource:powder_niobium_tiny 1
fragment_cerium hbm1201resource:powder_cerium_tiny 1
fragment_lanthanium hbm1201resource:powder_lanthanium_tiny 1
fragment_actinium hbm1201resource:powder_actinium_tiny 1
fragment_boron hbm1201resource:powder_boron_tiny 1
fragment_meteorite hbm1201resource:powder_meteorite_tiny 1
block_meteor hbm1201resource:powder_meteorite 10
enchanted_book hbm1201resource:powder_magic 1
meteor_polished hbm1201resource:powder_meteorite 1
meteor_brick hbm1201resource:powder_meteorite 1
meteor_brick_mossy hbm1201resource:powder_meteorite 1
meteor_brick_cracked hbm1201resource:powder_meteorite 1
meteor_brick_chiseled hbm1201resource:powder_meteorite 1
meteor_pillar hbm1201resource:powder_meteorite 1
ore_rare hbm1201resource:powder_desh_mix 1
ingot_schrabidate hbm1201resource:powder_schrabidate 1
block_schrabidate hbm1201resource:powder_schrabidate 9
ore_tektite_osmiridium hbm1201resource:powder_tektite 1
dirt hbm1201resource:dust 1
can_empty hbm1201resource:powder_aluminium 2
chunk_ore_rare hbm1201resource:powder_desh_mix 1
block_slag hbm1201resource:powder_cement 4
drive_flash_broken hbm1201resource:powder_polymer 2
drive_disk_broken hbm1201resource:powder_polymer 4
lapis_dust hbm1201resource:powder_cobalt_tiny 1
crystal_schraranium hbm1201resource:nugget_schrabidium 3
ingot_schraranium hbm1201resource:nugget_schrabidium 2
steel_poles hbm1201resource:powder_steel_tiny 2
steel_roof hbm1201resource:powder_steel_tiny 9
steel_wall hbm1201resource:powder_steel_tiny 9
skeleton_skull hbm1201resource:biomass 4
wither_skeleton_skull hbm1201resource:biomass 4
zombie_head hbm1201resource:biomass 4
player_head hbm1201resource:biomass 4
creeper_head hbm1201resource:biomass 4
EOF

# L29 (1060): PUREX feasible recipes (3; getResultItem is EMPTY so check existence).
check_recipe_exists "hbm1201machine:purex/purex_flashgold"
check_recipe_exists "hbm1201machine:purex/purex_flashlead"
check_recipe_exists "hbm1201machine:purex/purex_schraranium"

# L30 (1061): blocker item recipes (crystallizer dyes/willow, printing stamps, resin,
# item_expensive chain, protoreactor, rpa plate, blueprints, crystal circuit).
check_recipe "hbm1201machine:crystallizer/mustardwillow_cadmium" "hbm1201resource:powder_cadmium" 1
for c in black white red yellow green blue; do
  for oil in woodoil fishoil lightoil; do
    check_recipe "hbm1201machine:crystallizer/dye_${c}_${oil}" "hbm1201resource:chemical_dye_${c}" 4
  done
done
for i in 1 2 3 4 5 6 7 8; do
  check_recipe "hbm1201machine:press_printing${i}" "hbm1201resource:page_of_${i}" 1
done
check_recipe "hbm1201machine:press_flat_resin" "hbm1201resource:ball_resin" 1
check_recipe "hbm1201machine:assembly_exsteelplating" "hbm1201resource:item_expensive_steel_plating" 1
check_recipe "hbm1201machine:assembly_exheavyframe" "hbm1201resource:item_expensive_heavy_frame" 1
check_recipe "hbm1201machine:assembly_excircuit" "hbm1201resource:item_expensive_circuit" 1
check_recipe "hbm1201machine:assembly_exleadplating" "hbm1201resource:item_expensive_lead_plating" 1
check_recipe "hbm1201machine:assembly_exferroplating" "hbm1201resource:item_expensive_ferro_plating" 1
check_recipe "hbm1201machine:assembly_excomputer" "hbm1201resource:item_expensive_computer" 1
check_recipe "hbm1201machine:assembly_bronzetubes" "hbm1201resource:item_expensive_bronze_tubes" 1
check_recipe "hbm1201machine:assembly_explastic" "hbm1201resource:item_expensive_plastic" 1
check_recipe "hbm1201machine:assembly_exgold" "hbm1201resource:item_expensive_gold_dust" 1
check_recipe "hbm1201machine:assembly_protoreactor" "hbm1201resource:dysfunctional_reactor" 1
check_recipe "hbm1201machine:assembly_rpa_plate" "hbm1201nuclear:rpa_plate" 1
check_recipe_exists "hbm1201machine:precass/precass_crystalcircuit"
check_recipe_exists "hbm1201machine:precass/precass_blueprints"
check_recipe_exists "hbm1201machine:precass/precass_beigeprints"
check_recipe_exists "hbm1201machine:supercomputer/com_blueprints"
check_recipe_exists "hbm1201machine:supercomputer/com_beigeprints"

# L31 (1062): sand_mix/gravel_diamond/boxcar/rebar blocks, ilmenite + TiCl4 chain, vitrification.
for b in sand_mix_boron sand_mix_lead sand_mix_uranium sand_mix_polonium sand_mix_quartz          gravel_diamond boxcar rebar; do
  check_block "hbm1201resource:$b"
done
check_block "hbm1201resource:titanium_tetrachloride_fluid"
check_recipe "hbm1201machine:crafting_materials/sand_mix_boron" "hbm1201resource:sand_mix_boron" 8
check_recipe "hbm1201machine:crafting_materials/sand_mix_lead" "hbm1201resource:sand_mix_lead" 8
check_recipe "hbm1201machine:crafting_materials/sand_mix_uranium" "hbm1201resource:sand_mix_uranium" 8
check_recipe "hbm1201machine:crafting_materials/sand_mix_polonium" "hbm1201resource:sand_mix_polonium" 8
check_recipe "hbm1201machine:crafting_materials/sand_mix_quartz" "hbm1201resource:sand_mix_quartz" 1
check_recipe "hbm1201machine:crafting_materials/rebar_steel" "hbm1201resource:rebar" 8
check_recipe "hbm1201machine:arc_furnace_ilmenite_ingot" "hbm1201resource:ingot_titanium" 3
check_recipe "hbm1201machine:arc_furnace_sand_mix_quartz" "hbm1201machine:glass_quartz" 1
check_recipe "hbm1201machine:crystallizer/gravel_diamond" "hbm1201resource:crystal_diamond" 1
check_recipe "hbm1201machine:crystallizer/rebar_concrete" "hbm1201machine:concrete_rebar" 1
check_recipe_exists "hbm1201machine:rotary_furnace/titanium_tetrachloride"
check_recipe_exists "hbm1201machine:pyrooven/pyro_titanium_tetrachloride"
check_recipe_exists "hbm1201machine:chemical_plant/chemplant_ticl4"
check_recipe "hbm1201machine:shredder_diamond_ore" "hbm1201resource:gravel_diamond" 2
check_recipe "hbm1201machine:shredder_ore_sellafield_diamond" "hbm1201resource:gravel_diamond" 2
check_recipe "hbm1201machine:shredder_boxcar" "hbm1201resource:powder_steel" 32
check_recipe_exists "hbm1201machine:purex/purex_vitliquid"
check_recipe_exists "hbm1201machine:purex/purex_vitgaseous"
check_recipe_exists "hbm1201machine:purex/purex_vitsolid"

# L32 (1063): PUREX ZIRNOX/plate fuel/WATZ/schrabzirnox (28).
for r in purex/purex_zirnoxnu purex/purex_zirnoxmeu purex/purex_zirnoxthmeu purex/purex_zirnoxmox purex/purex_zirnoxmep purex/purex_zirnoxheu233 purex/purex_zirnoxheu235 purex/purex_zirnoxles purex/purex_zirnoxzfbmox purex/purex_platemox purex/purex_platepu238be purex/purex_platepu239 purex/purex_platera226be purex/purex_platesa326 purex/purex_plateu233 purex/purex_plateu235 purex/purex_watzschrab purex/purex_watzhes purex/purex_watzmes purex/purex_watzles purex/purex_watzhen purex/purex_watzmeu purex/purex_watzmep purex/purex_watzlead purex/purex_watzboron purex/purex_watzdu purex/purex_watznaqadria purex/purex_schrabzirnox; do
  check_recipe_exists "hbm1201machine:${r}"
done

# L33 (1064): simple non-weapon items recipes.
check_recipe "hbm1201machine:crafting_materials/nitra_from_small" "hbm1201resource:nitra" 1
check_recipe "hbm1201machine:crafting_materials/nitra_small_from_nitra" "hbm1201resource:nitra_small" 4
check_recipe "hbm1201machine:crafting_materials/crayon_red" "hbm1201resource:crayon" 4
check_recipe "hbm1201machine:crafting_materials/protection_charm" "hbm1201resource:protection_charm" 1
check_recipe "hbm1201machine:crafting_materials/meteor_charm" "hbm1201resource:meteor_charm" 1
check_recipe "hbm1201machine:crafting_materials/neutrino_lens" "hbm1201resource:neutrino_lens" 1
check_recipe "hbm1201machine:crafting_materials/gas_tester" "hbm1201resource:gas_tester" 1
check_recipe "hbm1201machine:crafting_materials/ballistic_gauntlet" "hbm1201resource:ballistic_gauntlet" 1
check_recipe "hbm1201machine:crafting_materials/analysis_tool" "hbm1201resource:analysis_tool" 1
check_recipe "hbm1201machine:crafting_materials/settings_tool" "hbm1201resource:settings_tool" 1
check_recipe "hbm1201machine:crafting_materials/reacher" "hbm1201resource:reacher" 1
check_recipe "hbm1201machine:crafting_materials/toolbox" "hbm1201resource:toolbox" 1
check_recipe "hbm1201machine:crafting_materials/acetylene_torch" "hbm1201resource:acetylene_torch" 1
check_recipe "hbm1201machine:crafting_materials/rebar_placer" "hbm1201resource:rebar_placer" 1
check_recipe "hbm1201machine:crafting_materials/matchstick" "hbm1201resource:matchstick" 16
check_recipe "hbm1201machine:crafting_materials/boat_rubber" "hbm1201resource:boat_rubber" 1
check_recipe "hbm1201machine:smelt_rag_damp" "hbm1201resource:rag" 1
check_recipe "hbm1201machine:smelt_rag_piss" "hbm1201resource:rag" 1

# L34 (1065): medical/food item recipes.
check_recipe "hbm1201machine:crafting_materials/balefire_and_ham" "hbm1201resource:balefire_and_ham" 1
check_recipe "hbm1201machine:crafting_materials/peas" "hbm1201resource:peas" 1
check_recipe "hbm1201machine:crafting_materials/canteen_vodka" "hbm1201resource:canteen_vodka" 1
check_recipe "hbm1201machine:crafting_materials/syringe_antidote" "hbm1201resource:syringe_antidote" 6
check_recipe "hbm1201machine:crafting_materials/syringe_poison" "hbm1201resource:syringe_poison" 1
check_recipe "hbm1201machine:crafting_materials/syringe_awesome" "hbm1201resource:syringe_awesome" 1
check_recipe "hbm1201machine:crafting_materials/fmn" "hbm1201resource:fmn" 1
check_recipe "hbm1201machine:crafting_materials/five_htp" "hbm1201resource:five_htp" 1
check_recipe "hbm1201machine:crafting_materials/cigarette" "hbm1201resource:cigarette" 16
check_recipe "hbm1201machine:crafting_materials/iv_empty" "hbm1201resource:iv_empty" 4
check_recipe "hbm1201machine:crafting_materials/iv_xp_empty" "hbm1201resource:iv_xp_empty" 1
check_recipe "hbm1201machine:crafting_materials/stealth_boy" "hbm1201resource:stealth_boy" 1
check_recipe "hbm1201machine:smelt_glyphid_meat" "hbm1201resource:glyphid_meat_grilled" 1

# L35 (1066): armor recipes (liquidator set / mask / olde gas mask).
check_recipe "hbm1201machine:crafting_materials/liquidator_plate" "hbm1201nuclear:liquidator_plate" 1
check_recipe "hbm1201machine:crafting_materials/liquidator_legs" "hbm1201nuclear:liquidator_legs" 1
check_recipe "hbm1201machine:crafting_materials/liquidator_boots" "hbm1201nuclear:liquidator_boots" 1
check_recipe "hbm1201machine:crafting_materials/gas_mask_olde" "hbm1201nuclear:gas_mask_olde" 1
check_recipe "hbm1201machine:crafting_materials/mask_of_infamy" "hbm1201nuclear:mask_of_infamy" 1

# L36 (1068): guide book item/recipe; Patchouli is optional, the server must load without it.
check_recipe "hbm1201machine:crafting_materials/guide_book" "hbm1201machine:guide_book" 1

# L37 (1069): starter-guide alignment: rag mask recipes + the missing flat stamp recipes.
check_recipe "hbm1201machine:crafting_armor/mask_rag" "hbm1201nuclear:mask_rag" 1
check_recipe "hbm1201machine:crafting_armor/mask_piss" "hbm1201nuclear:mask_piss" 1
for stamp in stone iron steel titanium obsidian desh; do
  check_recipe "hbm1201machine:crafting_materials/stamp_${stamp}_flat" "hbm1201resource:stamp_${stamp}_flat" 1
  check_recipe "hbm1201machine:crafting_materials/stamp_${stamp}_flat_nether" "hbm1201resource:stamp_${stamp}_flat" 1
done

# L11: vitrified nuclear waste items/block and the waste storage blocks.
check_recipe "hbm1201machine:crafting_materials/vitrified_waste_tiny_to_item" \
    "hbm1201machine:nuclear_waste_vitrified" 1
check_recipe "hbm1201machine:crafting_materials/vitrified_waste_item_to_tiny" \
    "hbm1201machine:nuclear_waste_vitrified_tiny" 9
check_recipe "hbm1201machine:crafting_materials/vitrified_waste_block" \
    "hbm1201resource:block_waste_vitrified" 1
check_recipe "hbm1201machine:crafting_materials/vitrified_waste_from_block" \
    "hbm1201machine:nuclear_waste_vitrified" 9
for b in block_waste block_waste_painted block_waste_vitrified; do
  check_block "hbm1201resource:$b"
done

# L11b: old gas cloud blocks (chlorine / coal / asbestos / monoxide / flammable / explosive / tomb).
for b in chlorine_gas gas_coal gas_asbestos gas_monoxide gas_flammable gas_explosive gas_radon_tomb; do
  check_block "hbm1201machine:$b"
done

# L11c: redstone-powered vents and the chlorine seal.
for b in vent_chlorine vent_cloud vent_pink_cloud vent_chlorine_seal; do
  check_block "hbm1201machine:$b"
done

# L15: legacy generic doors (vault / fire / seals / airlock ...).
for b in vault_door fire_door transition_seal secure_access_door large_vehicle_door \
         qe_containment qe_sliding_door round_airlock_door water_door; do
  check_block "hbm1201machine:$b"
done


# 1075: satellite + space component recipes (1.0.27 / CE).
check_recipe "hbm1201machine:crafting_materials/ducttape" "hbm1201resource:ducttape" 4
check_recipe "hbm1201machine:crafting_materials/canister_empty" "hbm1201resource:canister_empty" 2
check_recipe "hbm1201machine:crafting_materials/fluid_barrel_empty" "hbm1201resource:fluid_barrel_empty" 2
check_recipe "hbm1201machine:crafting_materials/circuit_pcb" "hbm1201resource:circuit_pcb" 1
check_recipe "hbm1201machine:crafting_materials/photo_panel" "hbm1201resource:photo_panel" 1
check_recipe "hbm1201machine:crafting_materials/coil_gold" "hbm1201resource:coil_gold" 1
check_recipe "hbm1201machine:crafting_materials/crystal_xen" "hbm1201resource:crystal_xen" 1
check_recipe "hbm1201machine:crafting_materials/red_cable_classic" "hbm1201machine:red_cable_classic" 16
check_recipe "hbm1201machine:chemical_plant/chemplant_battery_lithium" "hbm1201resource:battery_lithium" 1
check_recipe "hbm1201machine:assembly_machines/ass_thruster_nuclear" "hbm1201resource:thruster_nuclear" 1
check_recipe "hbm1201machine:assembly_crystal_circuit" "hbm1201resource:circuit_crystal" 1
check_recipe "hbm1201machine:ass_part_hde" "hbm1201resource:part_generic_heavy_duty_element" 1
check_recipe "hbm1201machine:assembly_machines/ass_satellite_base" "hbm1201machine:sat_base" 1
check_recipe "hbm1201machine:assembly_machines/ass_satellite_head_mapper" "hbm1201machine:sat_head_mapper" 1
check_recipe "hbm1201machine:assembly_machines/ass_satellite_head_scanner" "hbm1201machine:sat_head_scanner" 1
check_recipe "hbm1201machine:assembly_machines/ass_satellite_head_radar" "hbm1201machine:sat_head_radar" 1
check_recipe "hbm1201machine:assembly_machines/ass_satellite_head_laser" "hbm1201machine:sat_head_laser" 1
check_recipe "hbm1201machine:assembly_machines/ass_satellite_head_resonator" "hbm1201machine:sat_head_resonator" 1
check_recipe "hbm1201machine:arc_welder_sat_mapper" "hbm1201machine:sat_mapper" 1
check_recipe "hbm1201machine:arc_welder_sat_scanner" "hbm1201machine:sat_scanner" 1
check_recipe "hbm1201machine:arc_welder_sat_radar" "hbm1201machine:sat_radar" 1
check_recipe "hbm1201machine:arc_welder_sat_laser" "hbm1201machine:sat_laser" 1
check_recipe "hbm1201machine:arc_welder_sat_resonator" "hbm1201machine:sat_resonator" 1
check_recipe "hbm1201machine:assembly_machines/ass_satellite_relay" "hbm1201machine:sat_foeq" 1
check_recipe "hbm1201machine:assembly_machines/ass_satellite_miner" "hbm1201machine:sat_miner" 1
check_recipe "hbm1201machine:assembly_machines/ass_satellite_lunar_miner" "hbm1201machine:sat_lunar_miner" 1
check_recipe "hbm1201machine:assembly_machines/ass_satellite_detector" "hbm1201machine:sat_detector" 1
check_recipe "hbm1201machine:assembly_machines/ass_satellite_science" "hbm1201machine:sat_science" 1
check_recipe "hbm1201machine:anvil_construction/sat_gerald" "hbm1201machine:sat_gerald" 1
check_recipe "hbm1201machine:sat_relay" "hbm1201machine:sat_relay" 1
check_recipe "hbm1201machine:assembly_machines/ass_missile_assembly" "hbm1201machine:missile_assembly" 1
check_recipe "hbm1201machine:assembly_machines/ass_soyuz" "hbm1201machine:missile_soyuz" 1
check_recipe "hbm1201machine:assembly_machines/ass_soyuz_lander" "hbm1201machine:missile_soyuz_lander" 1
check_recipe "hbm1201machine:assembly_machines/ass_shuttle_missile" "hbm1201machine:missile_shuttle" 1
check_recipe "hbm1201machine:assembly_machines/ass_stealth_missile" "hbm1201machine:missile_stealth" 1
check_recipe "hbm1201machine:assembly_machines/ass_lambda_rocket" "hbm1201machine:missile_lambda" 1
check_recipe "hbm1201machine:anvil_construction/missile_doomsday" "hbm1201machine:missile_doomsday" 1
check_recipe "hbm1201machine:mp_thruster_15_balefire_large_rad" "hbm1201machine:mp_thruster_15_balefire_large_rad" 1
check_recipe "hbm1201machine:assembly_machines/ass_mp_warhead_15_boxcar" "hbm1201machine:mp_warhead_15_boxcar" 1
check_recipe "hbm1201machine:assembly_machines/ass_struct_soyuz_core" "hbm1201machine:struct_soyuz_core" 1
check_recipe "hbm1201machine:struct_launcher" "hbm1201resource:struct_launcher" 8
check_recipe "hbm1201machine:struct_scaffold" "hbm1201resource:struct_scaffold" 8


# 1076: decorative recipes (CE 104 minus 5 missing-source + ICF legacy; plus 3 deps).
check_recipe "hbm1201machine:crafting_deco/asphalt_light" "hbm1201machine:asphalt_light" 1
check_recipe "hbm1201machine:crafting_deco/asphalt_slab" "hbm1201machine:asphalt_slab" 6
check_recipe "hbm1201machine:crafting_deco/barbed_wire" "hbm1201machine:barbed_wire" 16
check_recipe "hbm1201machine:crafting_deco/barbed_wire_fire" "hbm1201machine:barbed_wire_fire" 8
check_recipe "hbm1201machine:crafting_deco/barbed_wire_poison" "hbm1201machine:barbed_wire_poison" 8
check_recipe "hbm1201machine:crafting_deco/barbed_wire_ultradeath" "hbm1201machine:barbed_wire_ultradeath" 4
check_recipe "hbm1201machine:crafting_deco/barbed_wire_wither" "hbm1201machine:barbed_wire_wither" 8
check_recipe "hbm1201machine:crafting_deco/brick_asbestos_slab" "hbm1201machine:brick_asbestos_slab" 6
check_recipe "hbm1201machine:crafting_deco/brick_asbestos_stairs" "hbm1201machine:brick_asbestos_stairs" 4
check_recipe "hbm1201machine:crafting_deco/brick_compound_slab" "hbm1201machine:brick_compound_slab" 6
check_recipe "hbm1201machine:crafting_deco/brick_compound_stairs" "hbm1201machine:brick_compound_stairs" 4
check_recipe "hbm1201machine:crafting_deco/brick_concrete" "hbm1201machine:brick_concrete" 4
check_recipe "hbm1201machine:crafting_deco/brick_concrete_broken" "hbm1201machine:brick_concrete_broken" 6
check_recipe "hbm1201machine:crafting_deco/brick_concrete_broken_slab" "hbm1201machine:brick_concrete_broken_slab" 6
check_recipe "hbm1201machine:crafting_deco/brick_concrete_broken_stairs" "hbm1201machine:brick_concrete_broken_stairs" 4
check_recipe "hbm1201machine:crafting_deco/brick_concrete_cracked" "hbm1201machine:brick_concrete_cracked" 6
check_recipe "hbm1201machine:crafting_deco/brick_concrete_cracked_slab" "hbm1201machine:brick_concrete_cracked_slab" 6
check_recipe "hbm1201machine:crafting_deco/brick_concrete_cracked_stairs" "hbm1201machine:brick_concrete_cracked_stairs" 4
check_recipe "hbm1201machine:crafting_deco/brick_concrete_mossy" "hbm1201machine:brick_concrete_mossy" 8
check_recipe "hbm1201machine:crafting_deco/brick_concrete_mossy_slab" "hbm1201machine:brick_concrete_mossy_slab" 6
check_recipe "hbm1201machine:crafting_deco/brick_concrete_mossy_stairs" "hbm1201machine:brick_concrete_mossy_stairs" 4
check_recipe "hbm1201machine:crafting_deco/brick_concrete_slab" "hbm1201machine:brick_concrete_slab" 6
check_recipe "hbm1201machine:crafting_deco/brick_concrete_stairs" "hbm1201machine:brick_concrete_stairs" 4
check_recipe "hbm1201machine:crafting_deco/brick_ducrete" "hbm1201machine:brick_ducrete" 4
check_recipe "hbm1201machine:crafting_deco/brick_ducrete_slab" "hbm1201machine:brick_ducrete_slab" 6
check_recipe "hbm1201machine:crafting_deco/brick_ducrete_stairs" "hbm1201machine:brick_ducrete_stairs" 4
check_recipe "hbm1201machine:crafting_deco/brick_fire_slab" "hbm1201machine:brick_fire_slab" 6
check_recipe "hbm1201machine:crafting_deco/brick_fire_stairs" "hbm1201machine:brick_fire_stairs" 4
check_recipe "hbm1201machine:crafting_deco/brick_light_slab" "hbm1201machine:brick_light_slab" 6
check_recipe "hbm1201machine:crafting_deco/brick_light_stairs" "hbm1201machine:brick_light_stairs" 4
check_recipe "hbm1201machine:crafting_deco/brick_obsidian_slab" "hbm1201machine:brick_obsidian_slab" 6
check_recipe "hbm1201machine:crafting_deco/brick_obsidian_stairs" "hbm1201machine:brick_obsidian_stairs" 4
check_recipe "hbm1201machine:crafting_deco/concrete_asbestos_slab" "hbm1201machine:concrete_asbestos_slab" 6
check_recipe "hbm1201machine:crafting_deco/concrete_asbestos_stairs" "hbm1201machine:concrete_asbestos_stairs" 4
check_recipe "hbm1201machine:crafting_deco/concrete_slab" "hbm1201machine:concrete_slab" 6
check_recipe "hbm1201machine:crafting_deco/concrete_smooth_slab" "hbm1201machine:concrete_smooth_slab" 6
check_recipe "hbm1201machine:crafting_deco/concrete_smooth_stairs" "hbm1201machine:concrete_smooth_stairs" 4
check_recipe "hbm1201machine:crafting_deco/concrete_stairs" "hbm1201machine:concrete_stairs" 4
check_recipe "hbm1201machine:crafting_deco/deco_rbmk" "hbm1201machine:deco_rbmk" 8
check_recipe "hbm1201machine:crafting_deco/deco_rbmk_smooth" "hbm1201machine:deco_rbmk_smooth" 1
check_recipe "hbm1201machine:crafting_deco/depth_brick" "hbm1201machine:depth_brick" 4
check_recipe "hbm1201machine:crafting_deco/depth_nether_brick" "hbm1201machine:depth_nether_brick" 4
check_recipe "hbm1201machine:crafting_deco/depth_nether_tiles" "hbm1201machine:depth_nether_tiles" 4
check_recipe "hbm1201machine:crafting_deco/depth_tiles" "hbm1201machine:depth_tiles" 4
check_recipe "hbm1201machine:crafting_deco/ducrete" "hbm1201machine:ducrete" 4
check_recipe "hbm1201machine:crafting_deco/ducrete_slab" "hbm1201machine:ducrete_slab" 6
check_recipe "hbm1201machine:crafting_deco/ducrete_smooth_slab" "hbm1201machine:ducrete_smooth_slab" 6
check_recipe "hbm1201machine:crafting_deco/ducrete_smooth_stairs" "hbm1201machine:ducrete_smooth_stairs" 4
check_recipe "hbm1201machine:crafting_deco/ducrete_stairs" "hbm1201machine:ducrete_stairs" 4
check_recipe "hbm1201machine:crafting_deco/glass_polarized" "hbm1201machine:glass_polarized" 4
check_recipe "hbm1201machine:crafting_deco/glass_trinitite" "hbm1201machine:glass_trinitite" 1
check_recipe "hbm1201machine:crafting_deco/lightstone_bricks" "hbm1201machine:lightstone_bricks" 4
check_recipe "hbm1201machine:crafting_deco/lightstone_bricks_chiseled" "hbm1201machine:lightstone_bricks_chiseled" 1
check_recipe "hbm1201machine:crafting_deco/lightstone_bricks_slab" "hbm1201machine:lightstone_bricks_slab" 6
check_recipe "hbm1201machine:crafting_deco/lightstone_bricks_stairs" "hbm1201machine:lightstone_bricks_stairs" 4
check_recipe "hbm1201machine:crafting_deco/lightstone_chiseled" "hbm1201machine:lightstone_chiseled" 1
check_recipe "hbm1201machine:crafting_deco/lightstone_tile" "hbm1201machine:lightstone_tile" 4
check_recipe "hbm1201machine:crafting_deco/lightstone_tile_slab" "hbm1201machine:lightstone_tile_slab" 6
check_recipe "hbm1201machine:crafting_deco/lightstone_tile_stairs" "hbm1201machine:lightstone_tile_stairs" 4
check_recipe "hbm1201machine:crafting_deco/lightstone_unrefined" "hbm1201machine:lightstone_unrefined" 4
check_recipe "hbm1201machine:crafting_deco/meteor_battery" "hbm1201machine:meteor_battery" 1
check_recipe "hbm1201machine:crafting_deco/meteor_brick" "hbm1201machine:meteor_brick" 4
check_recipe "hbm1201machine:crafting_deco/meteor_brick_cracked" "hbm1201machine:meteor_brick_cracked" 6
check_recipe "hbm1201machine:crafting_deco/meteor_brick_mossy" "hbm1201machine:meteor_brick_mossy" 8
check_recipe "hbm1201machine:crafting_deco/meteor_pillar" "hbm1201machine:meteor_pillar" 2
check_recipe "hbm1201machine:crafting_deco/meteor_polished" "hbm1201machine:meteor_polished" 4
check_recipe "hbm1201machine:crafting_deco/pipe_anchor" "hbm1201machine:pipe_anchor" 2
check_recipe "hbm1201machine:crafting_deco/reinforced_brick" "hbm1201machine:reinforced_brick" 4
check_recipe "hbm1201machine:crafting_deco/reinforced_brick_slab" "hbm1201machine:reinforced_brick_slab" 6
check_recipe "hbm1201machine:crafting_deco/reinforced_brick_stairs" "hbm1201machine:reinforced_brick_stairs" 4
check_recipe "hbm1201machine:crafting_deco/reinforced_ducrete" "hbm1201machine:reinforced_ducrete" 4
check_recipe "hbm1201machine:crafting_deco/reinforced_glass" "hbm1201machine:reinforced_glass" 4
check_recipe "hbm1201machine:crafting_deco/reinforced_glass_pane" "hbm1201machine:reinforced_glass_pane" 16
check_recipe "hbm1201machine:crafting_deco/reinforced_stone_slab" "hbm1201machine:reinforced_stone_slab" 6
check_recipe "hbm1201machine:crafting_deco/reinforced_stone_stairs" "hbm1201machine:reinforced_stone_stairs" 4
check_recipe "hbm1201machine:crafting_deco/spotlight_fluoro" "hbm1201machine:spotlight_fluoro" 8
check_recipe "hbm1201machine:crafting_deco/spotlight_halogen" "hbm1201machine:spotlight_halogen" 8
check_recipe "hbm1201machine:crafting_deco/spotlight_incandescent" "hbm1201machine:spotlight_incandescent" 8
check_recipe "hbm1201machine:crafting_deco/steel_beam" "hbm1201machine:steel_beam" 8
check_recipe "hbm1201machine:crafting_deco/steel_corner" "hbm1201machine:steel_corner" 1
check_recipe "hbm1201machine:crafting_deco/steel_grate" "hbm1201machine:steel_grate" 4
check_recipe "hbm1201machine:crafting_deco/steel_grate_wide" "hbm1201machine:steel_grate_wide" 4
check_recipe "hbm1201machine:crafting_deco/steel_poles" "hbm1201machine:steel_poles" 16
check_recipe "hbm1201machine:crafting_deco/steel_roof" "hbm1201machine:steel_roof" 2
check_recipe "hbm1201machine:crafting_deco/steel_scaffold_red" "hbm1201machine:steel_scaffold_red" 8
check_recipe "hbm1201machine:crafting_deco/steel_scaffold_white" "hbm1201machine:steel_scaffold_white" 8
check_recipe "hbm1201machine:crafting_deco/steel_scaffold_yellow" "hbm1201machine:steel_scaffold_yellow" 8
check_recipe "hbm1201machine:crafting_deco/steel_wall" "hbm1201machine:steel_wall" 4
check_recipe "hbm1201machine:crafting_deco/struct_watz_core" "hbm1201machine:struct_watz_core" 1
check_recipe "hbm1201machine:crafting_deco/floodlight" "hbm1201nuclear:floodlight" 2
check_recipe "hbm1201machine:crafting_deco/concrete" "hbm1201resource:concrete" 4
check_recipe "hbm1201machine:crafting_deco/glass_trinitite_from_red" "hbm1201machine:glass_trinitite" 1
check_recipe "hbm1201machine:crafting_deco/coil_tungsten" "hbm1201resource:coil_tungsten" 1
check_recipe "hbm1201machine:crafting_deco/circuit_capacitor" "hbm1201resource:circuit_capacitor" 1
check_recipe "hbm1201machine:assembly_machines/ass_watz_cooler" "hbm1201machine:watz_cooler" 3
check_recipe "hbm1201machine:assembly_machines/ass_barbed_wire_acid" "hbm1201machine:barbed_wire_acid" 8
check_recipe "hbm1201machine:assembly_machines/ass_lamp_tritium_blue_off" "hbm1201machine:lamp_tritium_blue_off" 1
check_recipe "hbm1201machine:assembly_machines/ass_lamp_tritium_green_off" "hbm1201machine:lamp_tritium_green_off" 1
check_recipe "hbm1201machine:assembly_machines/ass_cmb_brick" "hbm1201resource:cmb_brick" 8
check_recipe "hbm1201machine:assembly_machines/ass_cmb_brick_reinforced" "hbm1201resource:cmb_brick_reinforced" 8
check_recipe "hbm1201machine:assembly_machines/ass_struct_torus_core" "hbm1201machine:struct_torus_core" 1
check_recipe "hbm1201machine:anvil_construction/depth_dnt" "hbm1201machine:depth_dnt" 1


# 1077: tools + SILEX + RBMK disassembly.
check_recipe "hbm1201machine:crafting_tools/mirror_tool" "hbm1201machine:mirror_tool" 1
check_recipe "hbm1201machine:crafting_tools/defuser_gold" "hbm1201nuclear:defuser_gold" 1
check_recipe "hbm1201machine:crafting_tools/detonator" "hbm1201nuclear:detonator" 1
check_recipe "hbm1201machine:crafting_tools/detonator_deadman" "hbm1201nuclear:detonator_deadman" 1
check_recipe "hbm1201machine:crafting_tools/detonator_de" "hbm1201nuclear:detonator_de" 1
check_recipe "hbm1201machine:crafting_tools/detonator_laser" "hbm1201nuclear:detonator_laser" 1
check_recipe "hbm1201machine:crafting_tools/detonator_multi" "hbm1201nuclear:detonator_multi" 1
check_recipe "hbm1201machine:crafting_tools/igniter" "hbm1201nuclear:igniter" 1
check_recipe "hbm1201machine:crafting_tools/power_net_tool" "hbm1201resource:power_net_tool" 1
check_recipe "hbm1201machine:crafting_tools/screwdriver" "hbm1201resource:screwdriver" 1
check_recipe "hbm1201machine:crafting_tools/screwdriver_desh" "hbm1201resource:screwdriver_desh" 1
check_recipe "hbm1201machine:crafting_tools/wrench" "hbm1201resource:wrench" 1
check_recipe "hbm1201machine:crafting_tools/wrench_flipped" "hbm1201resource:wrench_flipped" 1
check_recipe "hbm1201machine:crafting_rbmk/disassemble_balefire" "hbm1201machine:rbmk_pellet_balefire" 8
check_recipe "hbm1201machine:crafting_rbmk/disassemble_balefire_gold" "hbm1201machine:rbmk_pellet_balefire_gold" 8
check_recipe "hbm1201machine:crafting_rbmk/disassemble_drx" "hbm1201machine:rbmk_pellet_drx" 8
check_recipe "hbm1201machine:crafting_rbmk/disassemble_flashlead" "hbm1201machine:rbmk_pellet_flashlead" 8
check_recipe "hbm1201machine:crafting_rbmk/disassemble_hea241" "hbm1201machine:rbmk_pellet_hea241" 8
check_recipe "hbm1201machine:crafting_rbmk/disassemble_hea242" "hbm1201machine:rbmk_pellet_hea242" 8
check_recipe "hbm1201machine:crafting_rbmk/disassemble_heaus" "hbm1201machine:rbmk_pellet_heaus" 8
check_recipe "hbm1201machine:crafting_rbmk/disassemble_hen" "hbm1201machine:rbmk_pellet_hen" 8
check_recipe "hbm1201machine:crafting_rbmk/disassemble_hep239" "hbm1201machine:rbmk_pellet_hep239" 8
check_recipe "hbm1201machine:crafting_rbmk/disassemble_hep241" "hbm1201machine:rbmk_pellet_hep241" 8
check_recipe "hbm1201machine:crafting_rbmk/disassemble_hes" "hbm1201machine:rbmk_pellet_hes" 8
check_recipe "hbm1201machine:crafting_rbmk/disassemble_heu233" "hbm1201machine:rbmk_pellet_heu233" 8
check_recipe "hbm1201machine:crafting_rbmk/disassemble_heu235" "hbm1201machine:rbmk_pellet_heu235" 8
check_recipe "hbm1201machine:crafting_rbmk/disassemble_lea" "hbm1201machine:rbmk_pellet_lea" 8
check_recipe "hbm1201machine:crafting_rbmk/disassemble_leaus" "hbm1201machine:rbmk_pellet_leaus" 8
check_recipe "hbm1201machine:crafting_rbmk/disassemble_lep" "hbm1201machine:rbmk_pellet_lep" 8
check_recipe "hbm1201machine:crafting_rbmk/disassemble_les" "hbm1201machine:rbmk_pellet_les" 8
check_recipe "hbm1201machine:crafting_rbmk/disassemble_mea" "hbm1201machine:rbmk_pellet_mea" 8
check_recipe "hbm1201machine:crafting_rbmk/disassemble_men" "hbm1201machine:rbmk_pellet_men" 8
check_recipe "hbm1201machine:crafting_rbmk/disassemble_mep" "hbm1201machine:rbmk_pellet_mep" 8
check_recipe "hbm1201machine:crafting_rbmk/disassemble_mes" "hbm1201machine:rbmk_pellet_mes" 8
check_recipe "hbm1201machine:crafting_rbmk/disassemble_meu" "hbm1201machine:rbmk_pellet_meu" 8
check_recipe "hbm1201machine:crafting_rbmk/disassemble_mox" "hbm1201machine:rbmk_pellet_mox" 8
check_recipe "hbm1201machine:crafting_rbmk/disassemble_po210be" "hbm1201machine:rbmk_pellet_po210be" 8
check_recipe "hbm1201machine:crafting_rbmk/disassemble_pu238be" "hbm1201machine:rbmk_pellet_pu238be" 8
check_recipe "hbm1201machine:crafting_rbmk/disassemble_ra226be" "hbm1201machine:rbmk_pellet_ra226be" 8
check_recipe "hbm1201machine:crafting_rbmk/disassemble_thmeu" "hbm1201machine:rbmk_pellet_thmeu" 8
check_recipe "hbm1201machine:crafting_rbmk/disassemble_ueu" "hbm1201machine:rbmk_pellet_ueu" 8
check_recipe "hbm1201machine:crafting_rbmk/disassemble_uzh" "hbm1201machine:rbmk_pellet_uzh" 8
check_recipe "hbm1201machine:crafting_rbmk/disassemble_zfb_am_mix" "hbm1201machine:rbmk_pellet_zfb_am_mix" 8
check_recipe "hbm1201machine:crafting_rbmk/disassemble_zfb_bismuth" "hbm1201machine:rbmk_pellet_zfb_bismuth" 8
check_recipe "hbm1201machine:crafting_rbmk/disassemble_zfb_pu241" "hbm1201machine:rbmk_pellet_zfb_pu241" 8
check_recipe_exists "hbm1201machine:silex/fluid_puf6"
check_recipe_exists "hbm1201machine:silex/fluid_uf6"
check_recipe_exists "hbm1201machine:silex/nuclear_waste_long_depleted"
check_recipe_exists "hbm1201machine:silex/nuclear_waste_long"
check_recipe_exists "hbm1201machine:silex/nuclear_waste_short_depleted"
check_recipe_exists "hbm1201machine:silex/nuclear_waste_short"
check_recipe_exists "hbm1201machine:silex/powder_australium"
check_recipe_exists "hbm1201machine:silex/powder_lapis"
check_recipe_exists "hbm1201machine:silex/powder_plutonium"
check_recipe_exists "hbm1201machine:silex/powder_uranium"
check_recipe_exists "hbm1201machine:silex/pellet_balefire"
check_recipe_exists "hbm1201machine:silex/pellet_balefire_gold"
check_recipe_exists "hbm1201machine:silex/pellet_flashlead"
check_recipe_exists "hbm1201machine:silex/pellet_heaus"
check_recipe_exists "hbm1201machine:silex/pellet_hen"
check_recipe_exists "hbm1201machine:silex/pellet_hep241"
check_recipe_exists "hbm1201machine:silex/pellet_hep239"
check_recipe_exists "hbm1201machine:silex/pellet_hes"
check_recipe_exists "hbm1201machine:silex/pellet_heu233"
check_recipe_exists "hbm1201machine:silex/pellet_heu235"
check_recipe_exists "hbm1201machine:silex/pellet_leaus"
check_recipe_exists "hbm1201machine:silex/pellet_lep"
check_recipe_exists "hbm1201machine:silex/pellet_les"
check_recipe_exists "hbm1201machine:silex/pellet_men"
check_recipe_exists "hbm1201machine:silex/pellet_mep"
check_recipe_exists "hbm1201machine:silex/pellet_mes"
check_recipe_exists "hbm1201machine:silex/pellet_meu"
check_recipe_exists "hbm1201machine:silex/pellet_mox"
check_recipe_exists "hbm1201machine:silex/pellet_po210be"
check_recipe_exists "hbm1201machine:silex/pellet_pu238be"
check_recipe_exists "hbm1201machine:silex/pellet_ra226be"
check_recipe_exists "hbm1201machine:silex/pellet_thmeu"
check_recipe_exists "hbm1201machine:silex/pellet_ueu"
check_recipe_exists "hbm1201machine:silex/pellet_uzh"
check_recipe_exists "hbm1201machine:silex/pellet_zfb_am_mix"
check_recipe_exists "hbm1201machine:silex/pellet_zfb_bismuth"
check_recipe_exists "hbm1201machine:silex/pellet_zfb_pu241"


# 1078: watz + fluid ducts + armor + fusion (CE).
check_recipe "hbm1201machine:crafting_armor/armor_battery" "hbm1201nuclear:armor_battery" 1
check_recipe "hbm1201machine:crafting_armor/armor_battery_mk2" "hbm1201nuclear:armor_battery_mk2" 1
check_recipe "hbm1201machine:crafting_armor/armor_battery_mk3" "hbm1201nuclear:armor_battery_mk3" 1
check_recipe "hbm1201machine:assembly_machines/ass_bj_plate_jetpack" "hbm1201nuclear:bj_plate_jetpack" 1
check_recipe "hbm1201machine:crafting_armor/cladding_ghiorsium" "hbm1201nuclear:cladding_ghiorsium" 1
check_recipe "hbm1201machine:crafting_armor/cladding_iron" "hbm1201nuclear:cladding_iron" 1
check_recipe "hbm1201machine:crafting_armor/cladding_obsidian" "hbm1201nuclear:cladding_obsidian" 1
check_recipe "hbm1201machine:crafting_armor/cladding_paint" "hbm1201nuclear:cladding_paint" 1
check_recipe "hbm1201machine:crafting_armor/dns_plate" "hbm1201nuclear:dns_plate" 1
check_recipe "hbm1201machine:anvil_construction/fluid_duct_box_copper_0" "hbm1201machine:fluid_duct_box_copper_0" 1
check_recipe "hbm1201machine:anvil_construction/fluid_duct_box_copper_1" "hbm1201machine:fluid_duct_box_copper_1" 1
check_recipe "hbm1201machine:anvil_construction/fluid_duct_box_copper_2" "hbm1201machine:fluid_duct_box_copper_2" 1
check_recipe "hbm1201machine:anvil_construction/fluid_duct_box_copper_3" "hbm1201machine:fluid_duct_box_copper_3" 1
check_recipe "hbm1201machine:anvil_construction/fluid_duct_box_copper_4" "hbm1201machine:fluid_duct_box_copper_4" 1
check_recipe "hbm1201machine:anvil_construction/fluid_duct_box_silver_0" "hbm1201machine:fluid_duct_box_silver_0" 1
check_recipe "hbm1201machine:anvil_construction/fluid_duct_box_silver_1" "hbm1201machine:fluid_duct_box_silver_1" 1
check_recipe "hbm1201machine:anvil_construction/fluid_duct_box_silver_2" "hbm1201machine:fluid_duct_box_silver_2" 1
check_recipe "hbm1201machine:anvil_construction/fluid_duct_box_silver_3" "hbm1201machine:fluid_duct_box_silver_3" 1
check_recipe "hbm1201machine:anvil_construction/fluid_duct_box_silver_4" "hbm1201machine:fluid_duct_box_silver_4" 1
check_recipe "hbm1201machine:anvil_construction/fluid_duct_box_white_0" "hbm1201machine:fluid_duct_box_white_0" 1
check_recipe "hbm1201machine:anvil_construction/fluid_duct_box_white_1" "hbm1201machine:fluid_duct_box_white_1" 1
check_recipe "hbm1201machine:anvil_construction/fluid_duct_box_white_2" "hbm1201machine:fluid_duct_box_white_2" 1
check_recipe "hbm1201machine:anvil_construction/fluid_duct_box_white_3" "hbm1201machine:fluid_duct_box_white_3" 1
check_recipe "hbm1201machine:anvil_construction/fluid_duct_box_white_4" "hbm1201machine:fluid_duct_box_white_4" 1
check_recipe "hbm1201machine:anvil_construction/fluid_duct_exhaust_0" "hbm1201machine:fluid_duct_exhaust_0" 8
check_recipe "hbm1201machine:anvil_construction/fluid_duct_exhaust_1" "hbm1201machine:fluid_duct_exhaust_1" 8
check_recipe "hbm1201machine:anvil_construction/fluid_duct_exhaust_2" "hbm1201machine:fluid_duct_exhaust_2" 8
check_recipe "hbm1201machine:anvil_construction/fluid_duct_exhaust_3" "hbm1201machine:fluid_duct_exhaust_3" 8
check_recipe "hbm1201machine:anvil_construction/fluid_duct_exhaust_4" "hbm1201machine:fluid_duct_exhaust_4" 8
check_recipe "hbm1201machine:crafting_deco/fluid_duct_gauge" "hbm1201machine:fluid_duct_gauge" 1
check_recipe "hbm1201machine:crafting_deco/fluid_duct_paintable" "hbm1201machine:fluid_duct_paintable" 8
check_recipe "hbm1201machine:crafting_deco/fluid_identifier_multi" "hbm1201resource:fluid_identifier_multi" 1
check_recipe "hbm1201machine:assembly_machines/ass_fusion_boiler" "hbm1201machine:fusion_boiler" 1
check_recipe "hbm1201machine:assembly_machines/ass_fusion_breeder" "hbm1201machine:fusion_breeder" 1
check_recipe "hbm1201machine:assembly_machines/ass_fusion_collector" "hbm1201machine:fusion_collector" 1
check_recipe "hbm1201machine:assembly_machines/ass_fusion_component" "hbm1201machine:fusion_component" 2
check_recipe "hbm1201machine:assembly_machines/ass_fusion_coupler" "hbm1201machine:fusion_coupler" 1
check_recipe "hbm1201machine:assembly_machines/ass_fusion_klystron" "hbm1201machine:fusion_klystron" 1
check_recipe "hbm1201machine:assembly_machines/ass_fusion_mhdt" "hbm1201machine:fusion_mhdt" 1
check_recipe "hbm1201machine:crafting_armor/hev_battery" "hbm1201resource:hev_battery" 4
check_recipe "hbm1201machine:crafting_armor/insert_era" "hbm1201nuclear:insert_era" 1
check_recipe "hbm1201machine:crafting_armor/insert_esapi" "hbm1201nuclear:insert_esapi" 1
check_recipe "hbm1201machine:crafting_armor/insert_ghiorsium" "hbm1201nuclear:insert_ghiorsium" 1
check_recipe "hbm1201machine:crafting_armor/insert_polonium" "hbm1201nuclear:insert_polonium" 1
check_recipe "hbm1201machine:crafting_armor/insert_sapi" "hbm1201nuclear:insert_sapi" 1
check_recipe "hbm1201machine:crafting_armor/insert_xsapi" "hbm1201nuclear:insert_xsapi" 1
check_recipe "hbm1201machine:crafting_armor/insert_yharonite" "hbm1201nuclear:insert_yharonite" 1
check_recipe "hbm1201machine:crafting_armor/jetpack_boost" "hbm1201nuclear:jetpack_boost" 1
check_recipe "hbm1201machine:crafting_armor/jetpack_break" "hbm1201nuclear:jetpack_break" 1
check_recipe "hbm1201machine:crafting_armor/jetpack_fly" "hbm1201nuclear:jetpack_fly" 1
check_recipe "hbm1201machine:assembly_machines/ass_jetpack_tank" "hbm1201resource:jetpack_tank" 1
check_recipe "hbm1201machine:crafting_armor/jetpack_vector" "hbm1201nuclear:jetpack_vector" 1
check_recipe "hbm1201machine:anvil_construction/red_cable_box_0" "hbm1201machine:red_cable_box_0" 16
check_recipe "hbm1201machine:anvil_construction/red_cable_box_1" "hbm1201machine:red_cable_box_1" 16
check_recipe "hbm1201machine:anvil_construction/red_cable_box_2" "hbm1201machine:red_cable_box_2" 16
check_recipe "hbm1201machine:anvil_construction/red_cable_box_3" "hbm1201machine:red_cable_box_3" 16
check_recipe "hbm1201machine:anvil_construction/red_cable_box_4" "hbm1201machine:red_cable_box_4" 16
check_recipe "hbm1201machine:crafting_deco/red_cable_gauge" "hbm1201machine:red_cable_gauge" 1
check_recipe "hbm1201machine:crafting_deco/red_cable_paintable" "hbm1201machine:red_cable_paintable" 16
check_recipe "hbm1201machine:crafting_armor/robes_boots" "hbm1201nuclear:robes_boots" 1
check_recipe "hbm1201machine:crafting_armor/robes_helmet" "hbm1201nuclear:robes_helmet" 1
check_recipe "hbm1201machine:crafting_armor/robes_legs" "hbm1201nuclear:robes_legs" 1
check_recipe "hbm1201machine:crafting_armor/robes_plate" "hbm1201nuclear:robes_plate" 1
check_recipe "hbm1201machine:assembly_machines/ass_watz_element" "hbm1201machine:watz_element" 3
check_recipe "hbm1201machine:crafting_machines/watz_pellet_boron" "hbm1201machine:watz_pellet_boron" 1
check_recipe "hbm1201machine:crafting_machines/watz_pellet_du" "hbm1201machine:watz_pellet_du" 1
check_recipe "hbm1201machine:crafting_machines/watz_pellet_hen" "hbm1201machine:watz_pellet_hen" 1
check_recipe "hbm1201machine:crafting_machines/watz_pellet_hes" "hbm1201machine:watz_pellet_hes" 1
check_recipe "hbm1201machine:crafting_machines/watz_pellet_lead" "hbm1201machine:watz_pellet_lead" 1
check_recipe "hbm1201machine:crafting_machines/watz_pellet_les" "hbm1201machine:watz_pellet_les" 1
check_recipe "hbm1201machine:crafting_machines/watz_pellet_mep" "hbm1201machine:watz_pellet_mep" 1
check_recipe "hbm1201machine:crafting_machines/watz_pellet_mes" "hbm1201machine:watz_pellet_mes" 1
check_recipe "hbm1201machine:crafting_machines/watz_pellet_meu" "hbm1201machine:watz_pellet_meu" 1
check_recipe "hbm1201machine:crafting_machines/watz_pellet_schrabidium" "hbm1201machine:watz_pellet_schrabidium" 1
check_recipe "hbm1201machine:crafting_machines/watz_pump" "hbm1201machine:watz_pump" 1


# 1079: circuits + batteries + RTG pellets + watz_end/armor_table.
check_recipe "hbm1201machine:crafting_materials/circuit_capacitor_tantalium" "hbm1201resource:circuit_capacitor_tantalium" 1
check_recipe "hbm1201machine:crafting_materials/circuit_controller_chassis" "hbm1201resource:circuit_controller_chassis" 1
check_recipe "hbm1201machine:crafting_materials/circuit_numitron" "hbm1201resource:circuit_numitron" 3
check_recipe "hbm1201machine:crafting_materials/circuit_vacuum_tube" "hbm1201resource:circuit_vacuum_tube" 1
check_recipe "hbm1201machine:chemical_plant/chemplant_battery_lead" "hbm1201resource:battery_lead" 1
check_recipe "hbm1201machine:crafting_materials/battery_potato" "hbm1201resource:battery_potato" 1
check_recipe "hbm1201machine:crafting_materials/battery_potatos" "hbm1201resource:battery_potatos" 1
check_recipe "hbm1201machine:chemical_plant/chemplant_battery_quantum" "hbm1201resource:battery_quantum" 1
check_recipe "hbm1201machine:crafting_materials/battery_redstone" "hbm1201resource:battery_redstone" 1
check_recipe "hbm1201machine:crafting_materials/battery_sc_am241" "hbm1201resource:battery_sc_am241" 1
check_recipe "hbm1201machine:crafting_materials/battery_sc_au198" "hbm1201resource:battery_sc_au198" 1
check_recipe "hbm1201machine:crafting_materials/battery_sc_co60" "hbm1201resource:battery_sc_co60" 1
check_recipe "hbm1201machine:crafting_materials/battery_sc_empty" "hbm1201resource:battery_sc_empty" 1
check_recipe "hbm1201machine:crafting_materials/battery_sc_pb209" "hbm1201resource:battery_sc_pb209" 1
check_recipe "hbm1201machine:crafting_materials/battery_sc_po210" "hbm1201resource:battery_sc_po210" 1
check_recipe "hbm1201machine:crafting_materials/battery_sc_pu238" "hbm1201resource:battery_sc_pu238" 1
check_recipe "hbm1201machine:crafting_materials/battery_sc_ra226" "hbm1201resource:battery_sc_ra226" 1
check_recipe "hbm1201machine:crafting_materials/battery_sc_tc99" "hbm1201resource:battery_sc_tc99" 1
check_recipe "hbm1201machine:crafting_materials/battery_sc_waste" "hbm1201resource:battery_sc_waste" 1
check_recipe "hbm1201machine:chemical_plant/chemplant_battery_schrabidium" "hbm1201resource:battery_schrabidium" 1
check_recipe "hbm1201machine:chemical_plant/chemplant_battery_sodium" "hbm1201resource:battery_sodium" 1
check_recipe "hbm1201machine:crafting_materials/battery_spark" "hbm1201resource:battery_spark" 1
check_recipe "hbm1201machine:crafting_materials/battery_trixite" "hbm1201resource:battery_trixite" 1
check_recipe "hbm1201machine:crafting_materials/pellet_rtg" "hbm1201machine:pellet_rtg" 1
check_recipe "hbm1201machine:crafting_materials/pellet_rtg_actinium" "hbm1201machine:pellet_rtg_actinium" 1
check_recipe "hbm1201machine:crafting_materials/pellet_rtg_americium" "hbm1201machine:pellet_rtg_americium" 1
check_recipe "hbm1201machine:crafting_materials/pellet_rtg_cobalt" "hbm1201machine:pellet_rtg_cobalt" 1
check_recipe "hbm1201machine:crafting_materials/pellet_rtg_gold" "hbm1201machine:pellet_rtg_gold" 1
check_recipe "hbm1201machine:crafting_materials/pellet_rtg_lead" "hbm1201machine:pellet_rtg_lead" 1
check_recipe "hbm1201machine:crafting_materials/pellet_rtg_polonium" "hbm1201machine:pellet_rtg_polonium" 1
check_recipe "hbm1201machine:crafting_materials/pellet_rtg_radium" "hbm1201machine:pellet_rtg_radium" 1
check_recipe "hbm1201machine:crafting_materials/pellet_rtg_strontium" "hbm1201machine:pellet_rtg_strontium" 1
check_recipe "hbm1201machine:crafting_materials/pellet_rtg_weak" "hbm1201machine:pellet_rtg_weak" 1
check_recipe "hbm1201machine:assembly_machines/ass_watz_end" "hbm1201machine:watz_end" 3
check_recipe "hbm1201machine:crafting_armor/armor_table" "hbm1201nuclear:armor_table" 1


# 1080: glass + rods + dyes + capacitors + lasers + drillbits + fins.
check_recipe "hbm1201machine:crafting_deco/glass_boron" "hbm1201machine:glass_boron" 1
check_recipe "hbm1201machine:crafting_deco/glass_lead" "hbm1201machine:glass_lead" 1
check_recipe "hbm1201machine:crafting_deco/glass_polonium" "hbm1201machine:glass_polonium" 1
check_recipe "hbm1201machine:crafting_deco/glass_uranium" "hbm1201machine:glass_uranium" 1
check_recipe "hbm1201machine:assembly_machines/ass_laser_crystal_cmb" "hbm1201machine:laser_crystal_cmb" 1
check_recipe "hbm1201machine:assembly_machines/ass_laser_crystal_co2" "hbm1201machine:laser_crystal_co2" 1
check_recipe "hbm1201machine:crafting_materials/rod_co" "hbm1201machine:rod_co" 1
check_recipe "hbm1201machine:crafting_materials/rod_dual_co" "hbm1201machine:rod_dual_co" 1
check_recipe "hbm1201machine:crafting_materials/rod_dual_lead" "hbm1201machine:rod_dual_lead" 1
check_recipe "hbm1201machine:crafting_materials/rod_dual_lithium" "hbm1201machine:rod_dual_lithium" 1
check_recipe "hbm1201machine:crafting_materials/rod_dual_ra226" "hbm1201machine:rod_dual_ra226" 1
check_recipe "hbm1201machine:crafting_materials/rod_dual_th232" "hbm1201machine:rod_dual_th232" 1
check_recipe "hbm1201machine:crafting_materials/rod_dual_u235" "hbm1201machine:rod_dual_u235" 1
check_recipe "hbm1201machine:crafting_materials/rod_dual_u238" "hbm1201machine:rod_dual_u238" 1
check_recipe "hbm1201machine:crafting_materials/rod_dual_uranium" "hbm1201machine:rod_dual_uranium" 1
check_recipe "hbm1201machine:crafting_materials/rod_lead" "hbm1201machine:rod_lead" 1
check_recipe "hbm1201machine:crafting_materials/rod_lithium" "hbm1201machine:rod_lithium" 1
check_recipe "hbm1201machine:crafting_materials/rod_quad_co" "hbm1201machine:rod_quad_co" 1
check_recipe "hbm1201machine:crafting_materials/rod_quad_lead" "hbm1201machine:rod_quad_lead" 1
check_recipe "hbm1201machine:crafting_materials/rod_quad_lithium" "hbm1201machine:rod_quad_lithium" 1
check_recipe "hbm1201machine:crafting_materials/rod_quad_ra226" "hbm1201machine:rod_quad_ra226" 1
check_recipe "hbm1201machine:crafting_materials/rod_quad_th232" "hbm1201machine:rod_quad_th232" 1
check_recipe "hbm1201machine:crafting_materials/rod_quad_u235" "hbm1201machine:rod_quad_u235" 1
check_recipe "hbm1201machine:crafting_materials/rod_quad_u238" "hbm1201machine:rod_quad_u238" 1
check_recipe "hbm1201machine:crafting_materials/rod_quad_uranium" "hbm1201machine:rod_quad_uranium" 1
check_recipe "hbm1201machine:crafting_materials/rod_ra226" "hbm1201machine:rod_ra226" 1
check_recipe "hbm1201machine:crafting_materials/rod_th232" "hbm1201machine:rod_th232" 1
check_recipe "hbm1201machine:crafting_materials/rod_u235" "hbm1201machine:rod_u235" 1
check_recipe "hbm1201machine:crafting_materials/rod_u238" "hbm1201machine:rod_u238" 1
check_recipe "hbm1201machine:crafting_materials/rod_uranium" "hbm1201machine:rod_uranium" 1
check_recipe "hbm1201machine:crafting_materials/chemical_dye_brown" "hbm1201resource:chemical_dye_brown" 2
check_recipe "hbm1201machine:crafting_materials/chemical_dye_cyan" "hbm1201resource:chemical_dye_cyan" 2
check_recipe "hbm1201machine:crafting_materials/chemical_dye_gray" "hbm1201resource:chemical_dye_gray" 2
check_recipe "hbm1201machine:crafting_materials/chemical_dye_lightblue" "hbm1201resource:chemical_dye_lightblue" 2
check_recipe "hbm1201machine:crafting_materials/chemical_dye_lime" "hbm1201resource:chemical_dye_lime" 2
check_recipe "hbm1201machine:crafting_materials/chemical_dye_magenta" "hbm1201resource:chemical_dye_magenta" 2
check_recipe "hbm1201machine:crafting_materials/chemical_dye_orange" "hbm1201resource:chemical_dye_orange" 2
check_recipe "hbm1201machine:crafting_materials/chemical_dye_pink" "hbm1201resource:chemical_dye_pink" 2
check_recipe "hbm1201machine:crafting_materials/chemical_dye_purple" "hbm1201resource:chemical_dye_purple" 2
check_recipe "hbm1201machine:crafting_materials/chemical_dye_silver" "hbm1201resource:chemical_dye_silver" 2
check_recipe "hbm1201machine:assembly_machines/ass_capacitor_bismuth" "hbm1201resource:capacitor_bismuth" 1
check_recipe "hbm1201machine:crafting_materials/capacitor_copper" "hbm1201resource:capacitor_copper" 1
check_recipe "hbm1201machine:assembly_machines/ass_capacitor_gold" "hbm1201resource:capacitor_gold" 1
check_recipe "hbm1201machine:assembly_machines/ass_capacitor_niobium" "hbm1201resource:capacitor_niobium" 1
check_recipe "hbm1201machine:assembly_machines/ass_capacitor_tantalum" "hbm1201resource:capacitor_tantalum" 1
check_recipe "hbm1201machine:crafting_materials/laser_crystal_bismuth" "hbm1201machine:laser_crystal_bismuth" 1
check_recipe "hbm1201machine:crafting_materials/laser_crystal_dnt" "hbm1201machine:laser_crystal_dnt" 1
check_recipe "hbm1201machine:assembly_machines/ass_drillbit_desh_diamond" "hbm1201resource:drillbit_desh_diamond" 1
check_recipe "hbm1201machine:assembly_machines/ass_drillbit_ferro_diamond" "hbm1201resource:drillbit_ferro_diamond" 1
check_recipe "hbm1201machine:assembly_machines/ass_drillbit_hss_diamond" "hbm1201resource:drillbit_hss_diamond" 1
check_recipe "hbm1201machine:assembly_machines/ass_drillbit_steel_diamond" "hbm1201resource:drillbit_steel_diamond" 1
check_recipe "hbm1201machine:assembly_machines/ass_drillbit_tcalloy_diamond" "hbm1201resource:drillbit_tcalloy_diamond" 1
check_recipe "hbm1201machine:crafting_materials/fins_big_steel" "hbm1201resource:fins_big_steel" 1
check_recipe "hbm1201machine:crafting_materials/fins_flat" "hbm1201resource:fins_flat" 1
check_recipe "hbm1201machine:crafting_materials/fins_quad_titanium" "hbm1201resource:fins_quad_titanium" 1
check_recipe "hbm1201machine:crafting_materials/fins_small_steel" "hbm1201resource:fins_small_steel" 1
check_recipe "hbm1201machine:crafting_materials/fins_tri_steel" "hbm1201resource:fins_tri_steel" 1


# 1081: small utility/material families.
check_recipe "hbm1201machine:crafting_materials/anvil_iron" "hbm1201nuclear:anvil_iron" 1
check_recipe "hbm1201machine:crafting_materials/anvil_lead" "hbm1201nuclear:anvil_lead" 1
check_recipe "hbm1201machine:crafting_materials/arc_electrode_desh" "hbm1201resource:arc_electrode_desh" 1
check_recipe "hbm1201machine:crafting_materials/arc_electrode_lanthanium" "hbm1201resource:arc_electrode_lanthanium" 1
check_recipe "hbm1201machine:crafting_materials/arc_electrode_saturnite" "hbm1201resource:arc_electrode_saturnite" 1
check_recipe "hbm1201machine:crafting_materials/bolt_lead" "hbm1201resource:bolt_lead" 16
check_recipe "hbm1201machine:crafting_materials/bolt_spike" "hbm1201resource:bolt_spike" 2
check_recipe "hbm1201machine:crafting_materials/bolt_steel" "hbm1201resource:bolt_steel" 16
check_recipe "hbm1201machine:crafting_materials/bolt_tungsten" "hbm1201resource:bolt_tungsten" 16
check_recipe "hbm1201machine:crafting_materials/coil_copper_torus" "hbm1201resource:coil_copper_torus" 2
check_recipe "hbm1201machine:crafting_materials/coil_gold_torus" "hbm1201resource:coil_gold_torus" 2
check_recipe "hbm1201machine:crafting_materials/coil_magnetized_tungsten" "hbm1201resource:coil_magnetized_tungsten" 1
check_recipe "hbm1201machine:crafting_materials/hand_drill" "hbm1201resource:hand_drill" 1
check_recipe "hbm1201machine:crafting_materials/hand_drill_desh" "hbm1201resource:hand_drill_desh" 1
check_recipe "hbm1201machine:crafting_materials/injector_5htp" "hbm1201resource:injector_5htp" 1
check_recipe "hbm1201machine:crafting_materials/injector_knife" "hbm1201resource:injector_knife" 1
check_recipe "hbm1201machine:crafting_materials/motor_bismuth" "hbm1201resource:motor_bismuth" 1
check_recipe "hbm1201machine:crafting_materials/motor_desh" "hbm1201resource:motor_desh" 1
check_recipe "hbm1201machine:crafting_materials/padlock" "hbm1201machine:padlock" 1
check_recipe "hbm1201machine:crafting_materials/padlock_reinforced" "hbm1201machine:padlock_reinforced" 1
check_recipe "hbm1201machine:crafting_materials/padlock_rusty" "hbm1201machine:padlock_rusty" 1
check_recipe "hbm1201machine:crafting_materials/padlock_unbreakable" "hbm1201machine:padlock_unbreakable" 1
check_recipe "hbm1201machine:crafting_materials/pads_rubber" "hbm1201nuclear:pads_rubber" 1
check_recipe "hbm1201machine:crafting_materials/pads_slime" "hbm1201nuclear:pads_slime" 1
check_recipe "hbm1201machine:crafting_materials/pads_static" "hbm1201nuclear:pads_static" 1
check_recipe "hbm1201machine:crafting_materials/part_generic_piston_electric" "hbm1201resource:part_generic_piston_electric" 4
check_recipe "hbm1201machine:crafting_materials/part_generic_piston_pneumatic" "hbm1201resource:part_generic_piston_pneumatic" 4
check_recipe "hbm1201machine:assembly_machines/ass_part_lithium" "hbm1201machine:part_lithium" 8
check_recipe "hbm1201machine:crafting_materials/pill_iodine" "hbm1201nuclear:pill_iodine" 8
check_recipe "hbm1201machine:crafting_materials/radaway" "hbm1201nuclear:radaway" 1
check_recipe "hbm1201machine:crafting_materials/radaway_flush" "hbm1201nuclear:radaway_flush" 1
check_recipe "hbm1201machine:crafting_materials/radaway_strong" "hbm1201nuclear:radaway_strong" 1
check_recipe "hbm1201machine:crafting_materials/egg_balefire" "hbm1201nuclear:egg_balefire" 1
check_recipe "hbm1201machine:crafting_materials/egg_balefire_shard" "hbm1201nuclear:egg_balefire_shard" 1
check_recipe "hbm1201machine:crafting_materials/vent_chlorine" "hbm1201machine:vent_chlorine" 1
check_recipe "hbm1201machine:crafting_materials/vent_chlorine_seal" "hbm1201machine:vent_chlorine_seal" 1
check_recipe "hbm1201machine:crafting_materials/anchor_remote" "hbm1201machine:anchor_remote" 1
check_recipe "hbm1201machine:crafting_materials/pole_top" "hbm1201machine:pole_top" 1
check_recipe "hbm1201machine:crafting_materials/reactor_sensor" "hbm1201machine:reactor_sensor" 1
check_recipe "hbm1201machine:crafting_materials/trapdoor_steel" "hbm1201machine:trapdoor_steel" 1
check_recipe "hbm1201machine:crafting_materials/bathwater_mk2" "hbm1201nuclear:bathwater_mk2" 1
check_recipe "hbm1201machine:crafting_materials/cargo_elevator" "hbm1201nuclear:cargo_elevator" 3
check_recipe "hbm1201machine:crafting_materials/fireworks" "hbm1201nuclear:fireworks" 1
check_recipe "hbm1201machine:crafting_materials/horseshoe_magnet" "hbm1201nuclear:horseshoe_magnet" 1
check_recipe "hbm1201machine:crafting_materials/industrial_magnet" "hbm1201nuclear:industrial_magnet" 1
check_recipe "hbm1201machine:crafting_materials/ink" "hbm1201nuclear:ink" 1
check_recipe "hbm1201machine:crafting_materials/medal_liquidator" "hbm1201nuclear:medal_liquidator" 1
check_recipe "hbm1201machine:crafting_materials/night_vision" "hbm1201nuclear:night_vision" 1
check_recipe "hbm1201machine:crafting_materials/radx" "hbm1201nuclear:radx" 1
check_recipe "hbm1201machine:crafting_materials/refueler" "hbm1201nuclear:refueler" 1
check_recipe "hbm1201machine:crafting_materials/bottle_opener" "hbm1201resource:bottle_opener" 1
check_recipe "hbm1201machine:crafting_materials/catalytic_converter" "hbm1201resource:catalytic_converter" 1
check_recipe "hbm1201machine:crafting_materials/cbt_device" "hbm1201resource:cbt_device" 1
check_recipe "hbm1201machine:crafting_materials/containment_box" "hbm1201resource:containment_box" 1
check_recipe "hbm1201machine:crafting_materials/crackpipe" "hbm1201resource:crackpipe" 1
check_recipe "hbm1201machine:crafting_materials/definitelyfood" "hbm1201resource:definitelyfood" 4
check_recipe "hbm1201machine:crafting_materials/gear_large_steel" "hbm1201resource:gear_large_steel" 1
check_recipe "hbm1201machine:crafting_materials/glowing_stew" "hbm1201resource:glowing_stew" 1
check_recipe "hbm1201machine:crafting_materials/lemon" "hbm1201resource:lemon" 1
check_recipe "hbm1201machine:crafting_materials/loops" "hbm1201resource:loops" 1
check_recipe "hbm1201machine:crafting_materials/pedestal_steel" "hbm1201resource:pedestal_steel" 1
check_recipe "hbm1201machine:crafting_materials/pin" "hbm1201resource:pin" 1
check_recipe "hbm1201machine:crafting_materials/piston_selenium" "hbm1201resource:piston_selenium" 1
check_recipe "hbm1201machine:crafting_materials/polaroid" "hbm1201resource:polaroid" 1
check_recipe "hbm1201machine:crafting_materials/safety_fuse" "hbm1201resource:safety_fuse" 8
check_recipe "hbm1201machine:crafting_materials/sawblade" "hbm1201resource:sawblade" 1
check_recipe "hbm1201machine:crafting_materials/schnitzel_vegan" "hbm1201resource:schnitzel_vegan" 3
check_recipe "hbm1201machine:crafting_materials/watch" "hbm1201resource:watch" 1
check_recipe "hbm1201machine:crafting_materials/wiring_red_copper" "hbm1201resource:wiring_red_copper" 1
check_recipe "hbm1201machine:crafting_materials/xanax" "hbm1201resource:xanax" 1


# 1082: circuit_star family (23 crystallizer + 5 crafting).
check_recipe "hbm1201machine:crystallizer/scrap_plastic_board_blank_peroxide" "hbm1201resource:circuit_star_piece_board_blank" 1
check_recipe "hbm1201machine:crystallizer/scrap_plastic_board_converter_peroxide" "hbm1201resource:circuit_star_piece_board_converter" 1
check_recipe "hbm1201machine:crystallizer/scrap_plastic_board_transistor_peroxide" "hbm1201resource:circuit_star_piece_board_transistor" 1
check_recipe "hbm1201machine:crystallizer/scrap_plastic_bridge_bios_peroxide" "hbm1201resource:circuit_star_piece_bridge_bios" 1
check_recipe "hbm1201machine:crystallizer/scrap_plastic_bridge_bus_peroxide" "hbm1201resource:circuit_star_piece_bridge_bus" 1
check_recipe "hbm1201machine:crystallizer/scrap_plastic_bridge_chipset_peroxide" "hbm1201resource:circuit_star_piece_bridge_chipset" 1
check_recipe "hbm1201machine:crystallizer/scrap_plastic_bridge_cmos_peroxide" "hbm1201resource:circuit_star_piece_bridge_cmos" 1
check_recipe "hbm1201machine:crystallizer/scrap_plastic_bridge_io_peroxide" "hbm1201resource:circuit_star_piece_bridge_io" 1
check_recipe "hbm1201machine:crystallizer/scrap_plastic_bridge_north_peroxide" "hbm1201resource:circuit_star_piece_bridge_north" 1
check_recipe "hbm1201machine:crystallizer/scrap_plastic_bridge_south_peroxide" "hbm1201resource:circuit_star_piece_bridge_south" 1
check_recipe "hbm1201machine:crystallizer/scrap_plastic_card_board_peroxide" "hbm1201resource:circuit_star_piece_card_board" 1
check_recipe "hbm1201machine:crystallizer/scrap_plastic_card_processor_peroxide" "hbm1201resource:circuit_star_piece_card_processor" 1
check_recipe "hbm1201machine:crystallizer/scrap_plastic_cpu_cache_peroxide" "hbm1201resource:circuit_star_piece_cpu_cache" 1
check_recipe "hbm1201machine:crystallizer/scrap_plastic_cpu_clock_peroxide" "hbm1201resource:circuit_star_piece_cpu_clock" 1
check_recipe "hbm1201machine:crystallizer/scrap_plastic_cpu_ext_peroxide" "hbm1201resource:circuit_star_piece_cpu_ext" 1
check_recipe "hbm1201machine:crystallizer/scrap_plastic_cpu_logic_peroxide" "hbm1201resource:circuit_star_piece_cpu_logic" 1
check_recipe "hbm1201machine:crystallizer/scrap_plastic_cpu_register_peroxide" "hbm1201resource:circuit_star_piece_cpu_register" 1
check_recipe "hbm1201machine:crystallizer/scrap_plastic_cpu_socket_peroxide" "hbm1201resource:circuit_star_piece_cpu_socket" 1
check_recipe "hbm1201machine:crystallizer/scrap_plastic_mem_16k_a_peroxide" "hbm1201resource:circuit_star_piece_mem_16k_a" 1
check_recipe "hbm1201machine:crystallizer/scrap_plastic_mem_16k_b_peroxide" "hbm1201resource:circuit_star_piece_mem_16k_b" 1
check_recipe "hbm1201machine:crystallizer/scrap_plastic_mem_16k_c_peroxide" "hbm1201resource:circuit_star_piece_mem_16k_c" 1
check_recipe "hbm1201machine:crystallizer/scrap_plastic_mem_16k_d_peroxide" "hbm1201resource:circuit_star_piece_mem_16k_d" 1
check_recipe "hbm1201machine:crystallizer/scrap_plastic_mem_socket_peroxide" "hbm1201resource:circuit_star_piece_mem_socket" 1
check_recipe "hbm1201machine:crafting_materials/circuit_star_component_card" "hbm1201resource:circuit_star_component_card" 1
check_recipe "hbm1201machine:crafting_materials/circuit_star_component_chipset" "hbm1201resource:circuit_star_component_chipset" 1
check_recipe "hbm1201machine:crafting_materials/circuit_star_component_cpu" "hbm1201resource:circuit_star_component_cpu" 1
check_recipe "hbm1201machine:crafting_materials/circuit_star_component_ram" "hbm1201resource:circuit_star_component_ram" 1
check_recipe "hbm1201machine:crafting_materials/circuit_star" "hbm1201resource:circuit_star" 1


# 1083: dynamite/ballistite and plant recipes.
check_recipe "hbm1201machine:crafting_materials/ballistite" "hbm1201resource:ballistite" 3
check_recipe "hbm1201machine:crafting_materials/solid_fuel_presto_triplet" "hbm1201machine:solid_fuel_presto_triplet" 1
check_recipe "hbm1201machine:crafting_materials/pill_herbal" "hbm1201resource:pill_herbal" 1
check_recipe "hbm1201machine:crafting_materials/plant_item_rope" "hbm1201resource:plant_item_rope" 4
check_recipe "hbm1201machine:crafting_materials/plant_item_tobacco" "hbm1201resource:plant_item_tobacco" 1
check_recipe "hbm1201machine:chemical_plant/chemplant_ball_dynamite" "hbm1201resource:ball_dynamite" 2
check_recipe "hbm1201machine:chemical_plant/chemplant_cordite" "hbm1201resource:cordite" 4


# 1084: ash_digamma/dungeon_chain blocks + glass_ash/shackles.
check_recipe "hbm1201machine:crafting_deco/glass_ash" "hbm1201machine:glass_ash" 1
check_recipe "hbm1201machine:crafting_materials/shackles" "hbm1201nuclear:shackles" 1
check_block "hbm1201resource:ash_digamma"
check_block "hbm1201resource:dungeon_chain"


# 1085: pellet_gas + inf_water + fluid tank + singularity chain.
check_recipe "hbm1201machine:crafting_materials/pellet_gas" "hbm1201resource:pellet_gas" 2
check_recipe "hbm1201machine:assembly_machines/ass_inf_water" "hbm1201resource:inf_water" 1
check_recipe "hbm1201machine:crafting_materials/inf_water_mk2" "hbm1201resource:inf_water_mk2" 1
check_recipe "hbm1201machine:crafting_materials/fluid_tank_empty" "hbm1201resource:fluid_tank_empty" 8
check_recipe "hbm1201machine:crafting_materials/fluid_tank_lead_empty" "hbm1201resource:fluid_tank_lead_empty" 4
check_recipe "hbm1201machine:assembly_machines/ass_singularity" "hbm1201resource:singularity" 1
check_recipe "hbm1201machine:crafting_materials/singularity_counter_resonant" "hbm1201resource:singularity_counter_resonant" 1
check_recipe "hbm1201machine:crafting_materials/singularity_super_heated" "hbm1201resource:singularity_super_heated" 1
check_recipe "hbm1201machine:crafting_materials/black_hole" "hbm1201resource:black_hole" 1
check_recipe "hbm1201machine:crafting_materials/singularity_spark" "hbm1201resource:singularity_spark" 1


# 1086: final remaining non-weapon recipes + placeholder blocks.
check_recipe "hbm1201machine:crafting_materials/tape_recorder" "hbm1201machine:tape_recorder" 4
check_recipe "hbm1201machine:crafting_materials/australium_iii" "hbm1201nuclear:australium_iii" 1
check_recipe "hbm1201machine:crafting_materials/black_diamond" "hbm1201nuclear:black_diamond" 1
check_recipe "hbm1201machine:anvil_construction/demon_core_open" "hbm1201nuclear:demon_core_open" 1
check_recipe "hbm1201machine:crafting_materials/gas_mask_filter_piss" "hbm1201nuclear:gas_mask_filter_piss" 1
check_recipe "hbm1201machine:crafting_materials/gas_mask_filter_rag" "hbm1201nuclear:gas_mask_filter_rag" 1
check_recipe "hbm1201machine:crafting_materials/jackt" "hbm1201nuclear:jackt" 1
check_recipe "hbm1201machine:crafting_materials/jackt2" "hbm1201nuclear:jackt2" 1
check_recipe "hbm1201machine:anvil_construction/wings_limp" "hbm1201nuclear:wings_limp" 1
check_recipe "hbm1201machine:anvil_smithing/wings_murk" "hbm1201nuclear:wings_murk" 1
check_recipe "hbm1201machine:anvil_construction/yellow_barrel" "hbm1201nuclear:yellow_barrel" 1
check_recipe "hbm1201machine:crafting_materials/balefire_and_steel" "hbm1201resource:balefire_and_steel" 1
check_recipe "hbm1201machine:crafting_materials/balefire_scrambled" "hbm1201resource:balefire_scrambled" 1
check_recipe "hbm1201machine:assembly_machines/ass_can_creature" "hbm1201resource:can_creature" 1
check_recipe "hbm1201machine:chemical_plant/chemplant_capacitor_spark" "hbm1201resource:capacitor_spark" 1
check_recipe "hbm1201machine:assembly_machines/ass_chocolate_milk" "hbm1201resource:chocolate_milk" 1
check_recipe "hbm1201machine:crafting_materials/gas_empty" "hbm1201resource:gas_empty" 2
check_recipe "hbm1201machine:assembly_machines/ass_item_expensive_cmb_tubes" "hbm1201resource:item_expensive_cmb_tubes" 1
check_recipe "hbm1201machine:crafting_materials/mucho_mango" "hbm1201resource:mucho_mango" 1
check_recipe "hbm1201machine:crafting_materials/pellet_antimatter" "hbm1201resource:pellet_antimatter" 1
check_recipe "hbm1201machine:crafting_materials/record_lc" "hbm1201resource:record_lc" 1
check_recipe "hbm1201machine:crafting_materials/record_ss" "hbm1201resource:record_ss" 1
check_recipe "hbm1201machine:crafting_materials/record_vc" "hbm1201resource:record_vc" 1
check_recipe "hbm1201machine:crafting_materials/rune_blank" "hbm1201resource:rune_blank" 1
check_recipe "hbm1201machine:crafting_materials/rune_dagaz" "hbm1201resource:rune_dagaz" 1
check_recipe "hbm1201machine:crafting_materials/rune_hagalaz" "hbm1201resource:rune_hagalaz" 1
check_recipe "hbm1201machine:crafting_materials/rune_isa" "hbm1201resource:rune_isa" 1
check_recipe "hbm1201machine:crafting_materials/rune_jera" "hbm1201resource:rune_jera" 1
check_recipe "hbm1201machine:crafting_materials/rune_thurisaz" "hbm1201resource:rune_thurisaz" 1
check_recipe "hbm1201machine:shredder_scrap_oil" "hbm1201resource:scrap_oil" 1
check_recipe "hbm1201machine:crafting_materials/syringe_taint" "hbm1201resource:syringe_taint" 1
check_recipe "hbm1201machine:crafting_materials/heart_container" "hbm1201nuclear:heart_container" 1
check_recipe "hbm1201machine:crafting_materials/heart_booster" "hbm1201nuclear:heart_booster" 1
check_recipe "hbm1201machine:crafting_materials/heart_fab" "hbm1201nuclear:heart_fab" 1
check_recipe "hbm1201machine:crafting_materials/decon" "hbm1201nuclear:decon" 1
check_recipe "hbm1201machine:crafting_materials/back_tesla" "hbm1201resource:back_tesla" 1
check_recipe "hbm1201machine:crafting_materials/drone_linker" "hbm1201resource:drone_linker" 1
check_block "hbm1201resource:rad_absorber"
check_block "hbm1201resource:tesla"
check_block "hbm1201resource:drone_waypoint"


# 1087: book_of_/holotape_damaged/bdcl (+ mush outgasser Java).
check_recipe "hbm1201machine:crafting_materials/book_of_" "hbm1201resource:book_of_" 1
check_recipe "hbm1201machine:crafting_materials/holotape_damaged" "hbm1201resource:holotape_damaged" 1
check_recipe "hbm1201machine:crafting_materials/bdcl" "hbm1201resource:bdcl" 1



# 1088: bobbleheads -> typed plastic scrap + Clawd assembly.
check_recipe "hbm1201machine:shredder_bobblehead_strength" "hbm1201resource:scrap_plastic_bridge_bios" 1
check_recipe "hbm1201machine:shredder_bobblehead_perception" "hbm1201resource:scrap_plastic_bridge_north" 1
check_recipe "hbm1201machine:shredder_bobblehead_endurance" "hbm1201resource:scrap_plastic_bridge_south" 1
check_recipe "hbm1201machine:shredder_bobblehead_charisma" "hbm1201resource:scrap_plastic_bridge_io" 1
check_recipe "hbm1201machine:shredder_bobblehead_intelligence" "hbm1201resource:scrap_plastic_bridge_bus" 1
check_recipe "hbm1201machine:shredder_bobblehead_agility" "hbm1201resource:scrap_plastic_bridge_chipset" 1
check_recipe "hbm1201machine:shredder_bobblehead_luck" "hbm1201resource:scrap_plastic_bridge_cmos" 1
check_recipe "hbm1201machine:shredder_bobblehead_bob" "hbm1201resource:scrap_plastic_cpu_socket" 1
check_recipe "hbm1201machine:shredder_bobblehead_frizzle" "hbm1201resource:scrap_plastic_cpu_clock" 1
check_recipe "hbm1201machine:shredder_bobblehead_pu238" "hbm1201resource:scrap_plastic_cpu_register" 1
check_recipe "hbm1201machine:shredder_bobblehead_vt" "hbm1201resource:scrap_plastic_cpu_ext" 1
check_recipe "hbm1201machine:shredder_bobblehead_doc" "hbm1201resource:scrap_plastic_cpu_cache" 1
check_recipe "hbm1201machine:shredder_bobblehead_bluehat" "hbm1201resource:scrap_plastic_mem_16k_a" 1
check_recipe "hbm1201machine:shredder_bobblehead_pheo" "hbm1201resource:scrap_plastic_mem_16k_b" 1
check_recipe "hbm1201machine:shredder_bobblehead_adam29" "hbm1201resource:scrap_plastic_mem_16k_c" 1
check_recipe "hbm1201machine:shredder_bobblehead_uffr" "hbm1201resource:scrap_plastic_mem_socket" 1
check_recipe "hbm1201machine:shredder_bobblehead_vaer" "hbm1201resource:scrap_plastic_mem_16k_d" 1
check_recipe "hbm1201machine:shredder_bobblehead_nos" "hbm1201resource:scrap_plastic_board_transistor" 1
check_recipe "hbm1201machine:shredder_bobblehead_drillgon" "hbm1201resource:scrap_plastic_cpu_logic" 1
check_recipe "hbm1201machine:shredder_bobblehead_cirno" "hbm1201resource:scrap_plastic_board_blank" 1
check_recipe "hbm1201machine:shredder_bobblehead_microwave" "hbm1201resource:scrap_plastic_board_converter" 1
check_recipe "hbm1201machine:shredder_bobblehead_peep" "hbm1201resource:scrap_plastic_card_board" 1
check_recipe "hbm1201machine:shredder_bobblehead_mellow" "hbm1201resource:scrap_plastic_card_processor" 1
check_recipe "hbm1201machine:shredder_bobblehead_abel" "hbm1201resource:scrap_plastic_cpu_register" 1
check_recipe "hbm1201machine:shredder_bobblehead_movblock" "hbm1201resource:scrap_plastic_cpu_logic" 1
check_recipe "hbm1201machine:shredder_bobblehead_leafia" "hbm1201resource:scrap_plastic_board_blank" 1
check_recipe "hbm1201machine:shredder_bobblehead_hacker6329" "hbm1201resource:scrap_plastic_card_board" 1
check_recipe "hbm1201machine:shredder_bobblehead_eos" "hbm1201resource:scrap_plastic_mem_16k_a" 1
check_recipe "hbm1201machine:shredder_bobblehead_golem" "hbm1201resource:scrap_plastic_cpu_cache" 1
check_recipe "hbm1201machine:shredder_bobblehead_norwood" "hbm1201resource:scrap_plastic_cpu_clock" 1
check_recipe "hbm1201machine:shredder_bobblehead_silentyeti" "hbm1201resource:scrap_plastic_cpu_register" 1
check_recipe "hbm1201machine:shredder_bobblehead_clawd" "hbm1201resource:scrap_plastic_card_processor" 1
check_recipe "hbm1201machine:assembly_machines/ass_bobbleclawd" "hbm1201resource:bobblehead_clawd" 1



# 1089: survival sources (egg_glyphid + anvil recycle + chest loot).
check_recipe "hbm1201machine:anvil_construction/recycle_egg_glyphid" "hbm1201resource:glyphid_meat" 2
check_recipe "hbm1201machine:anvil_construction/recycle_deco_computer" "hbm1201resource:crt_display" 1
check_recipe "hbm1201machine:anvil_construction/recycle_deco_crt" "hbm1201resource:crt_display" 1
check_recipe "hbm1201machine:anvil_construction/recycle_deco_crt_broken" "hbm1201resource:crt_display" 1
check_recipe "hbm1201machine:anvil_construction/recycle_deco_crt_blinking" "hbm1201resource:crt_display" 1
check_recipe "hbm1201machine:anvil_construction/recycle_deco_crt_bsod" "hbm1201resource:crt_display" 1
check_recipe "hbm1201machine:anvil_construction/recycle_deco_toaster" "hbm1201resource:plate_iron" 3
check_recipe "hbm1201machine:anvil_construction/recycle_deco_toaster_steel" "hbm1201resource:plate_steel" 3
check_recipe "hbm1201machine:anvil_construction/recycle_deco_toaster_wood" "hbm1201resource:powder_sawdust" 4
check_recipe "hbm1201machine:anvil_construction/recycle_filing_cabinet" "hbm1201resource:plate_steel" 2



# 1091: RBMK dynamic disassembly + SILEX staged pellets.
check_recipe "hbm1201machine:crafting_rbmk/disassemble_heu235" "hbm1201machine:rbmk_pellet_heu235" 8
check_recipe_exists "hbm1201machine:silex/pellet_heu235"
check_recipe_exists "hbm1201machine:silex/pellet_heu235_s0"
check_recipe_exists "hbm1201machine:silex/pellet_heu235_s9"
check_recipe_exists "hbm1201machine:silex/pellet_balefire_s0"
check_recipe_exists "hbm1201machine:silex/pellet_balefire"



# 1092: RBMK disassembly + staged SILEX behavior probe.
RBMK_PROBE=$(get "hbm radar rbmk_probe" | tee -a "$RCON_OUT")
check "rbmk/silex behavior probe" "rbmk_probe] PASS" "$RBMK_PROBE"



# 1093: absorber tiers + pellet stage icon assets.
check_recipe "hbm1201machine:crafting_materials/rad_absorber" "hbm1201resource:rad_absorber" 1
check_recipe "hbm1201machine:crafting_materials/rad_absorber_red" "hbm1201resource:rad_absorber_red" 1
check_recipe "hbm1201machine:crafting_materials/rad_absorber_green" "hbm1201resource:rad_absorber_green" 1
check_recipe "hbm1201machine:crafting_materials/rad_absorber_pink" "hbm1201resource:rad_absorber_pink" 1
check_block "hbm1201resource:rad_absorber_red"
check_block "hbm1201resource:rad_absorber_green"
check_block "hbm1201resource:rad_absorber_pink"



# 1094: Tesla Faraday / back_tesla / sound probe.
TESLA_PROBE=$(get "hbm radar tesla_probe" | tee -a "$RCON_OUT")
check "tesla faraday/back_tesla/sound probe" "tesla_probe] PASS" "$TESLA_PROBE"

# 1095: empty-bucket recovery from INPUT-only machine tanks.
FLUID_BUCKET_PROBE=$(get "hbm radar fluid_bucket_probe" | tee -a "$RCON_OUT")
check "empty bucket input-tank recovery probe" "fluid_bucket_probe] PASS" "$FLUID_BUCKET_PROBE"

# 1101: mold bootstrapping recipes (old AnvilRecipes shells/pipes, MineralRecipes billets,
# CraftingManager cast-iron-plate) so mold_shell / mold_pipe / mold_billet / mold_plate_cast can be made.
for mat in steel titanium copper aluminium saturn weaponsteel; do
  check_recipe "hbm1201machine:anvil_construction/shell_$mat" "hbm1201resource:shell_$mat" 1
done
for mat in steel copper aluminium lead dura iron rubber; do
  check_recipe "hbm1201machine:anvil_construction/pipe_$mat" "hbm1201resource:pipe_$mat" 1
done
check_recipe "hbm1201machine:crafting_materials/plate_cast_iron_from_bolts" "hbm1201resource:plate_cast_iron" 1
check_recipe "hbm1201machine:crafting_materials/billet_uranium_from_ingot" "hbm1201resource:billet_uranium" 3
check_recipe "hbm1201machine:crafting_materials/ingot_uranium_from_billet_uranium" "hbm1201resource:ingot_uranium" 2
check_recipe "hbm1201machine:crafting_materials/billet_uranium_from_nugget" "hbm1201resource:billet_uranium" 1
check_recipe "hbm1201machine:crafting_materials/nugget_uranium_from_billet_uranium" "hbm1201resource:nugget_uranium" 6
check_recipe "hbm1201machine:crafting_materials/billet_u235_from_ingot" "hbm1201resource:billet_u235" 3
check_recipe "hbm1201machine:crafting_materials/ingot_th232_from_billet_th232" "hbm1201resource:ingot_th232" 2
check_recipe "hbm1201machine:crafting_materials/billet_australium_lesser_from_nugget" "hbm1201resource:billet_australium_lesser" 1
check_recipe "hbm1201machine:crafting_materials/nugget_australium_lesser_from_billet_australium_lesser" "hbm1201resource:nugget_australium_lesser" 6
check_recipe "hbm1201machine:crafting_materials/billet_nuclear_waste_from_nugget" "hbm1201resource:billet_nuclear_waste" 1

# 1102: old shredder-blade bootstrap/repair recipes + mold_blades/mold_stamp input parity.
check_recipe "hbm1201machine:crafting_materials/blades_steel" "hbm1201resource:blades_steel" 1
check_recipe "hbm1201machine:crafting_materials/blades_titanium" "hbm1201resource:blades_titanium" 1
check_recipe "hbm1201machine:crafting_materials/blades_desh" "hbm1201resource:blades_desh" 1
check_recipe "hbm1201machine:crafting_materials/blades_steel_repair" "hbm1201resource:blades_steel" 1
check_recipe "hbm1201machine:crafting_materials/blades_titanium_repair" "hbm1201resource:blades_titanium" 1
check_recipe "hbm1201machine:anvil_smithing/anvil_mold_blades" "hbm1201resource:mold_blades" 1
check_recipe "hbm1201machine:anvil_smithing/anvil_mold_blades_titanium" "hbm1201resource:mold_blades" 1
check_recipe "hbm1201machine:anvil_smithing/anvil_mold_stamp" "hbm1201resource:mold_stamp" 1
check_recipe "hbm1201machine:anvil_smithing/anvil_mold_stamp_stone" "hbm1201resource:mold_stamp" 1
check_recipe "hbm1201machine:anvil_smithing/anvil_mold_stamp_steel" "hbm1201resource:mold_stamp" 1
check_recipe "hbm1201machine:anvil_smithing/anvil_mold_stamp_titanium" "hbm1201resource:mold_stamp" 1
check_recipe "hbm1201machine:anvil_smithing/anvil_mold_stamp_obsidian" "hbm1201resource:mold_stamp" 1

# 1096: explicit port tables + large-machine placement relocation + rockmill shell.
PORT_PROBE=$(get "hbm radar machine_port_probe" | tee -a "$RCON_OUT")
check "supercomputer/bigasstank/excavator/rockmill port tables" "machine_port_probe] PASS" "$PORT_PROBE"
get "forceload add -16 -16 80 64" >/dev/null
get "fill -8 99 0 80 99 60 minecraft:stone" >/dev/null
for spec in "machine_bigasstank 12 100 12" "machine_supercomputer 45 100 12" "machine_rockmill 12 100 45"; do
  set -- $spec
  place_out=$(get "hbm placeplayer $1 $2 $3 $4" | tee -a "$RCON_OUT")
  check "large machine relocation $1" "placeplayer] PASS.*machine=$1" "$place_out"
done

if grep -qE "Failed to parse|Couldn.t parse|Parsing error loading recipe|Invalid path in pack|Exception in thread \"Server thread\"" "$LOG"; then
  echo "  FAIL load exceptions"
  grep -E "Failed to parse|Couldn.t parse|Parsing error loading recipe|Exception in thread \"Server thread\"" "$LOG" | head -8
  FAIL=1
else
  echo "  PASS no load exceptions"
fi

rcon_stop() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "stop" >/dev/null 2>&1 || true; }
rcon_stop
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[machine-crafting] PASS" || echo "[machine-crafting] FAIL"
exit "$FAIL"
