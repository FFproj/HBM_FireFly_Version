// Adds the R4a RBMK fuel/storage names to the machine lang files without replacing existing keys.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const langDir = path.join(root,
    'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/lang');

const names = {
    rbmk_fuel_heu233: ['RBMK Fuel Rod (HEU-233)', 'RBMK 燃料棒（HEU-233）'],
    rbmk_fuel_uzh: ['RBMK Fuel Rod (UZH)', 'RBMK 燃料棒（UZH）'],
    rbmk_fuel_thmeu: ['RBMK Fuel Rod (ThMEU)', 'RBMK 燃料棒（ThMEU）'],
    rbmk_fuel_lep: ['RBMK Fuel Rod (LEP)', 'RBMK 燃料棒（LEP）'],
    rbmk_fuel_mep: ['RBMK Fuel Rod (MEP)', 'RBMK 燃料棒（MEP）'],
    rbmk_fuel_hep239: ['RBMK Fuel Rod (HEP-239)', 'RBMK 燃料棒（HEP-239）'],
    rbmk_fuel_hep241: ['RBMK Fuel Rod (HEP-241)', 'RBMK 燃料棒（HEP-241）'],
    rbmk_fuel_lea: ['RBMK Fuel Rod (LEA)', 'RBMK 燃料棒（LEA）'],
    rbmk_fuel_mea: ['RBMK Fuel Rod (MEA)', 'RBMK 燃料棒（MEA）'],
    rbmk_fuel_hea241: ['RBMK Fuel Rod (HEA-241)', 'RBMK 燃料棒（HEA-241）'],
    rbmk_fuel_hea242: ['RBMK Fuel Rod (HEA-242)', 'RBMK 燃料棒（HEA-242）'],
    rbmk_fuel_men: ['RBMK Fuel Rod (MEN)', 'RBMK 燃料棒（MEN）'],
    rbmk_fuel_hen: ['RBMK Fuel Rod (HEN)', 'RBMK 燃料棒（HEN）'],
    rbmk_fuel_mox: ['RBMK Fuel Rod (MOX)', 'RBMK 燃料棒（MOX）'],
    rbmk_fuel_les: ['RBMK Fuel Rod (LES)', 'RBMK 燃料棒（LES）'],
    rbmk_fuel_mes: ['RBMK Fuel Rod (MES)', 'RBMK 燃料棒（MES）'],
    rbmk_fuel_hes: ['RBMK Fuel Rod (HES)', 'RBMK 燃料棒（HES）'],
    rbmk_fuel_leaus: ['RBMK Fuel Rod (LEAUS)', 'RBMK 燃料棒（LEAUS）'],
    rbmk_fuel_heaus: ['RBMK Fuel Rod (HEAUS)', 'RBMK 燃料棒（HEAUS）'],
    rbmk_fuel_ra226be: ['RBMK Neutron Source (Ra226Be)', 'RBMK 中子源（Ra226Be）'],
    rbmk_fuel_pu238be: ['RBMK Neutron Source (Pu238Be)', 'RBMK 中子源（Pu238Be）'],
    rbmk_fuel_balefire_gold: ['RBMK Fuel Rod (Balefire Gold)', 'RBMK 燃料棒（狱火金）'],
    rbmk_fuel_flashlead: ['RBMK Fuel Rod (Flashlead)', 'RBMK 燃料棒（闪光铅）'],
    rbmk_fuel_balefire: ['RBMK Fuel Rod (Balefire)', 'RBMK 燃料棒（狱火）'],
    rbmk_fuel_zfb_bismuth: ['RBMK Fuel Rod (ZFB Bismuth)', 'RBMK 燃料棒（ZFB 铋）'],
    rbmk_fuel_zfb_pu241: ['RBMK Fuel Rod (ZFB Pu-241)', 'RBMK 燃料棒（ZFB 钚-241）'],
    rbmk_fuel_zfb_am_mix: ['RBMK Fuel Rod (ZFB AmMix)', 'RBMK 燃料棒（ZFB 镅混合）'],
    rbmk_fuel_drx: ['RBMK Fuel Rod (DRX)', 'RBMK 燃料棒（DRX）'],
    rbmk_fuel_test: ['RBMK Fuel Rod (Test)', 'RBMK 燃料棒（测试）'],
};

const add = (file, index) => {
    const target = path.join(langDir, file);
    const json = JSON.parse(fs.readFileSync(target, 'utf8'));
    for (const [id, pair] of Object.entries(names)) {
        json['item.hbm1201machine.' + id] = pair[index];
    }
    json['block.hbm1201machine.rbmk_storage'] = index === 0 ? 'RBMK Fuel Storage' : 'RBMK 燃料储罐';
    json['item.hbm1201machine.rbmk_lid_glass'] = index === 0 ? 'RBMK Glass Column Lid' : 'RBMK 玻璃柱盖';
    json['container.hbm1201machine.rbmk_storage'] = index === 0 ? 'RBMK Fuel Storage' : 'RBMK 燃料储罐';
    fs.writeFileSync(target, JSON.stringify(json, null, 2) + '\n');
};

add('en_us.json', 0);
add('zh_cn.json', 1);
console.log('rbmk r4a lang: ' + Object.keys(names).length + ' fuels + storage');
