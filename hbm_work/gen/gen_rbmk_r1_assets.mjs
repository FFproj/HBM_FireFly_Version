// Generates the R1 RBMK blockstates/models and copies the old 16x16 textures into the machine
// asset namespace. Idempotent: safe to re-run after changing the block list.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const oldTex = path.join(root, 'hbm_work/audit/jarclasses/assets/hbm/textures/blocks/rbmk');
const oldItem = path.join(root, 'hbm_work/audit/jarclasses/assets/hbm/textures/items');
const assets = path.join(root, 'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine');
const blockTex = path.join(assets, 'textures/block/rbmk');
const itemTex = path.join(assets, 'textures/item');
const blockstates = path.join(assets, 'blockstates');
const blockModels = path.join(assets, 'models/block');
const itemModels = path.join(assets, 'models/item');
const lootTables = path.join(root,
    'hbm1.20.1_machine/hbm1201machine/src/main/resources/data/hbm1201machine/loot_tables/blocks');

for (const dir of [blockTex, itemTex, blockstates, blockModels, itemModels, lootTables]) {
    fs.mkdirSync(dir, { recursive: true });
}

const write = (file, value) => {
    fs.mkdirSync(path.dirname(file), { recursive: true });
    fs.writeFileSync(file, JSON.stringify(value, null, 2) + '\n');
};

const writeLoot = (id) => write(path.join(lootTables, id + '.json'), {
    type: 'minecraft:block',
    pools: [{
        rolls: 1,
        bonus_rolls: 0,
        entries: [{ type: 'minecraft:item', name: 'hbm1201machine:' + id }],
        conditions: [{ condition: 'minecraft:survives_explosion' }]
    }]
});

const blocks = [
    { id: 'rbmk_blank', side: 'rbmk_blank_side', top: 'rbmk_blank_top' },
    { id: 'rbmk_moderator', side: 'rbmk_moderator_side', top: 'rbmk_moderator_top' },
    { id: 'rbmk_reflector', side: 'rbmk_reflector_side', top: 'rbmk_reflector_top' },
    { id: 'rbmk_absorber', side: 'rbmk_absorber_side', top: 'rbmk_absorber_top' },
    { id: 'rbmk_control', side: 'rbmk_control_side', top: 'rbmk_control_top' },
    { id: 'rbmk_rod', side: 'rbmk_element_glass_side', top: 'rbmk_element_glass_top' },
    { id: 'rbmk_boiler', side: 'rbmk_boiler_side', top: 'rbmk_boiler_top' },
    { id: 'rbmk_cooler', side: 'rbmk_cooler_side', top: 'rbmk_cooler_top' },
    { id: 'rbmk_heater', side: 'rbmk_heater_side', top: 'rbmk_heater_top' },
    { id: 'rbmk_control_auto', side: 'rbmk_control_auto_side', top: 'rbmk_control_auto_top' },
    { id: 'rbmk_storage', side: 'rbmk_storage_side', top: 'rbmk_storage_top' },
    { id: 'rbmk_outgasser', side: 'rbmk_outgasser_side', top: 'rbmk_outgasser_top' },
];

for (const block of blocks) {
    for (const tex of [block.side, block.top]) {
        fs.copyFileSync(path.join(oldTex, tex + '.png'), path.join(blockTex, tex + '.png'));
    }
    write(path.join(blockstates, block.id + '.json'), {
        variants: { '': { model: 'hbm1201machine:block/' + block.id } }
    });
    const model = {
        parent: 'minecraft:block/cube_bottom_top',
        textures: {
            side: 'hbm1201machine:block/rbmk/' + block.side,
            top: 'hbm1201machine:block/rbmk/' + block.top,
            bottom: 'hbm1201machine:block/rbmk/' + block.top
        }
    };
    if (block.id === 'rbmk_rod') model.render_type = 'minecraft:cutout';
    write(path.join(blockModels, block.id + '.json'), model);
    write(path.join(itemModels, block.id + '.json'), {
        parent: 'hbm1201machine:block/' + block.id
    });
    writeLoot(block.id);
}

// Console uses one 16x16 texture on all faces.
fs.copyFileSync(path.join(oldTex, 'rbmk_console.png'), path.join(blockTex, 'rbmk_console.png'));
write(path.join(blockstates, 'rbmk_console.json'), {
    variants: { '': { model: 'hbm1201machine:block/rbmk_console' } }
});
write(path.join(blockModels, 'rbmk_console.json'), {
    parent: 'minecraft:block/cube_all',
    textures: { all: 'hbm1201machine:block/rbmk/rbmk_console' }
});
write(path.join(itemModels, 'rbmk_console.json'), {
    parent: 'hbm1201machine:block/rbmk_console'
});
writeLoot('rbmk_console');

// Gauge and indicator share the old rbmk_display face.
fs.copyFileSync(path.join(oldTex, 'rbmk_display.png'),
    path.join(blockTex, 'rbmk_display.png'));
// Autoloader has a single legacy block face under textures/blocks/ (not the rbmk subfolder).
fs.copyFileSync(path.join(oldTex, '..', 'rbmk_autoloader.png'),
    path.join(blockTex, 'rbmk_autoloader.png'));
for (const id of ['rbmk_autoloader']) {
    write(path.join(blockstates, id + '.json'), {
        variants: { '': { model: 'hbm1201machine:block/' + id } }
    });
    write(path.join(blockModels, id + '.json'), {
        parent: 'minecraft:block/cube_all',
        textures: { all: 'hbm1201machine:block/rbmk/rbmk_autoloader' }
    });
    write(path.join(itemModels, id + '.json'), {
        parent: 'hbm1201machine:block/' + id
    });
    writeLoot(id);
}
for (const id of ['rbmk_gauge', 'rbmk_indicator']) {
    write(path.join(blockstates, id + '.json'), {
        variants: { '': { model: 'hbm1201machine:block/' + id } }
    });
    write(path.join(blockModels, id + '.json'), {
        parent: 'minecraft:block/cube_all',
        textures: { all: 'hbm1201machine:block/rbmk/rbmk_display' }
    });
    write(path.join(itemModels, id + '.json'), {
        parent: 'hbm1201machine:block/' + id
    });
    writeLoot(id);
}

// Fuel rod items.
// R4a extra fuels: [item id, texture id]. hep239 reuses the old short rbmk_fuel_hep texture.
const extraFuels = [
    ['rbmk_fuel_heu233', 'rbmk_fuel_heu233'], ['rbmk_fuel_uzh', 'rbmk_fuel_uzh'],
    ['rbmk_fuel_thmeu', 'rbmk_fuel_thmeu'], ['rbmk_fuel_lep', 'rbmk_fuel_lep'],
    ['rbmk_fuel_mep', 'rbmk_fuel_mep'], ['rbmk_fuel_hep239', 'rbmk_fuel_hep'],
    ['rbmk_fuel_hep241', 'rbmk_fuel_hep241'], ['rbmk_fuel_lea', 'rbmk_fuel_lea'],
    ['rbmk_fuel_mea', 'rbmk_fuel_mea'], ['rbmk_fuel_hea241', 'rbmk_fuel_hea241'],
    ['rbmk_fuel_hea242', 'rbmk_fuel_hea242'], ['rbmk_fuel_men', 'rbmk_fuel_men'],
    ['rbmk_fuel_hen', 'rbmk_fuel_hen'], ['rbmk_fuel_mox', 'rbmk_fuel_mox'],
    ['rbmk_fuel_les', 'rbmk_fuel_les'], ['rbmk_fuel_mes', 'rbmk_fuel_mes'],
    ['rbmk_fuel_hes', 'rbmk_fuel_hes'], ['rbmk_fuel_leaus', 'rbmk_fuel_leaus'],
    ['rbmk_fuel_heaus', 'rbmk_fuel_heaus'], ['rbmk_fuel_ra226be', 'rbmk_fuel_ra226be'],
    ['rbmk_fuel_pu238be', 'rbmk_fuel_pu238be'],
    ['rbmk_fuel_balefire_gold', 'rbmk_fuel_balefire_gold'],
    ['rbmk_fuel_flashlead', 'rbmk_fuel_flashlead'],
    ['rbmk_fuel_balefire', 'rbmk_fuel_balefire'],
    ['rbmk_fuel_zfb_bismuth', 'rbmk_fuel_zfb_bismuth'],
    ['rbmk_fuel_zfb_pu241', 'rbmk_fuel_zfb_pu241'],
    ['rbmk_fuel_zfb_am_mix', 'rbmk_fuel_zfb_am_mix'],
    ['rbmk_fuel_drx', 'rbmk_fuel_drx'], ['rbmk_fuel_test', 'rbmk_fuel_test'],
];

for (const [id, texture] of extraFuels) {
    fs.copyFileSync(path.join(oldItem, texture + '.png'), path.join(itemTex, texture + '.png'));
    write(path.join(itemModels, id + '.json'), {
        parent: 'minecraft:item/generated',
        textures: { layer0: 'hbm1201machine:item/' + texture }
    });
}

for (const id of ['rbmk_fuel_ueu', 'rbmk_fuel_meu', 'rbmk_fuel_heu235',
    'rbmk_fuel_po210be', 'rbmk_lid', 'rbmk_lid_glass']) {
    fs.copyFileSync(path.join(oldItem, id + '.png'), path.join(itemTex, id + '.png'));
    write(path.join(itemModels, id + '.json'), {
        parent: 'minecraft:item/generated',
        textures: { layer0: 'hbm1201machine:item/' + id }
    });
}

console.log('rbmk r4a assets: blocks=' + (blocks.length + 1) + ' items='
    + (extraFuels.length + 6));
