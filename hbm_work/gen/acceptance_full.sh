#!/usr/bin/env bash
# HBM 全量验收 v1: compile + dev gate + curated regression smoke suite.
# The curated suite covers the core systems and every content batch from P0 to P3.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
OUT="$ROOT/hbm_work/acceptance"
STAMP="$(date +%Y%m%d-%H%M%S)"
SUMMARY="$OUT/summary_$STAMP.tsv"
LOG="$OUT/acceptance_$STAMP.log"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$OUT"
: > "$SUMMARY"; : > "$LOG"
echo "acceptance $STAMP" | tee -a "$LOG"

# Optional subset for resumes/retries:
#   ONLY="smoke_a smoke_b"   run exactly these smokes
#   FROM=smoke_x             run the suite from this entry to the end
# A subset skips compile/dev_gate (they were verified by the interrupted full run).
SUBSET=0
if [ -n "${ONLY:-}" ] || [ -n "${FROM:-}" ]; then
  SUBSET=1
fi

if [ "$SUBSET" -eq 0 ]; then
  # 1) Compile (all three namespaces are in the machine module).
  ( cd "$MACH" && ./gradlew compileJava --offline ) >> "$LOG" 2>&1
  COMPILE=$?
  if [ "$COMPILE" -eq 0 ]; then
    printf 'compile\tPASS\t%s\n' "$(date +%H:%M:%S)" >> "$SUMMARY"
  else
    printf 'compile\tFAIL\t%s\n' "$(date +%H:%M:%S)" >> "$SUMMARY"
    echo "compile failed; see $LOG" >&2
    exit 1
  fi

  # 2) Audits / dev gate.
  ( cd "$ROOT" && bash hbm_work/gen/dev_gate.sh ) >> "$LOG" 2>&1
  GATE=$?
  printf 'dev_gate\t%s\t%s\n' "$([ "$GATE" -eq 0 ] && echo PASS || echo FAIL)" "$(date +%H:%M:%S)" >> "$SUMMARY"
fi

# 3) Curated regression suite: core systems + every P0-P3 batch.
SUITE=(
  smoke_power
  smoke_p0g
  smoke_processing_batch
  smoke_machine_recipes
  smoke_port_types
  smoke_pipe_filter
  smoke_boxduct
  smoke_exhaust
  smoke_anchor
  smoke_gauge_paint
  smoke_cable_variants
  smoke_tag_compat
  smoke_mass_storage
  smoke_foundry
  smoke_foundry_recipes
  smoke_radar_api
  smoke_satellite_data
  smoke_soyuz_core
  smoke_soyuz_launch
  smoke_rtg_furnaces
  smoke_rockmill
  smoke_thresher
  smoke_annihilator
  smoke_purex
  smoke_bigasstank
  smoke_supercomputer
  smoke_research_reactor
  smoke_breeder
  smoke_reactor_control
  smoke_tools
  smoke_food
  smoke_cans
  smoke_medical
  smoke_pills
  smoke_drinks
  smoke_can_drinks
  smoke_food_recipes
  smoke_special_food
  smoke_apples
  smoke_coffee
  smoke_crates
  smoke_loot_crates
  smoke_doors
  smoke_deco
  smoke_glass
  smoke_deco_models
  smoke_crt_toaster
  smoke_concrete
  smoke_steel
  smoke_deco2
  smoke_slabs
  smoke_brick_slabs
  smoke_colored_concrete
  smoke_brick_family
  smoke_brick_fire
  smoke_filing_cabinet
  smoke_scaffold
  smoke_lightstone
  smoke_reinforced_glass
  smoke_grate
  smoke_meteor
  smoke_forgotten
  smoke_spotlights
  smoke_mush
  smoke_huge_mush
  smoke_mush_soil
  smoke_ecology_registration
  smoke_ecology_stage
  smoke_radiation_ecology
  smoke_sculk_ecology
  smoke_plant_variants
  smoke_limestone_worldgen
  smoke_cluster_worldgen
  smoke_depth_cluster_worldgen
  smoke_geyser_worldgen
  smoke_meteor_impact
  smoke_nml_surface
  smoke_nml_biome
  smoke_ecology_advancements
  smoke_mob_spawns
  smoke_decon
  smoke_blast_furnace
  smoke_vending
  smoke_floodlight
  smoke_piston_inserter
  smoke_refueler
  smoke_cargo_elevator
  smoke_anvil
  smoke_machine_crafting
  smoke_gascentrifuge
  smoke_crystallizer
  smoke_cyclotron
  smoke_ladders
  smoke_large_doors
  smoke_legacy_doors
  smoke_acceptance_batch2
  smoke_acceptance_batch5_collision
  smoke_ui_offsets
  smoke_acceptance_batch4_visual
  smoke_pole_top
  smoke_drops
  smoke_turret_large
  smoke_features
  smoke_worldgen_gates
  smoke_platemetal
  smoke_l18_deco
  smoke_l19_deco
  smoke_l20_deco
)

if [ -n "${ONLY:-}" ]; then
  read -r -a SUITE <<< "$ONLY"
elif [ -n "${FROM:-}" ]; then
  START=0
  for i in "${!SUITE[@]}"; do
    if [ "${SUITE[$i]}" = "$FROM" ]; then START=$i; break; fi
  done
  SUITE=("${SUITE[@]:$START}")
fi

TOTAL=0; PASS=0; FAIL=0
for name in "${SUITE[@]}"; do
  script="$ROOT/hbm_work/gen/$name.sh"
  [ -f "$script" ] || { printf '%s\tSKIP\tmissing\n' "$name" >> "$SUMMARY"; continue; }
  TOTAL=$((TOTAL+1))
  echo "=== $name $(date +%H:%M:%S) ===" >> "$LOG"
  timeout 360 bash "$script" >> "$LOG" 2>&1
  code=$?
  if [ "$code" -eq 0 ]; then
    PASS=$((PASS+1)); status=PASS
  else
    FAIL=$((FAIL+1)); status=FAIL
  fi
  printf '%s\t%s\t%s\texit=%s\n' "$name" "$status" "$(date +%H:%M:%S)" "$code" >> "$SUMMARY"
  echo "$name $status"
done

printf 'TOTAL\t%s\tPASS\t%s\tFAIL\t%s\n' "$TOTAL" "$PASS" "$FAIL" >> "$SUMMARY"
echo "acceptance done: total=$TOTAL pass=$PASS fail=$FAIL"
echo "summary: $SUMMARY"
echo "log: $LOG"
[ "$FAIL" -eq 0 ] && exit 0 || exit 1
