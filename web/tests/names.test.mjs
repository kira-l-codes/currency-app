/**
 * Currency names and symbols: the web table must match Android's `CurrencyCatalog.fiat`, except for
 * the differences listed here on purpose (docs/DECISIONS.md, "Currency symbols on web").
 */
import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";

const kotlin = fs.readFileSync(new URL("../../app/src/main/java/com/lamahuissn/currency/data/Currencies.kt", import.meta.url), "utf8");
const web = fs.readFileSync(new URL("../app.js", import.meta.url), "utf8");

const str = (s) => s.replace(/\\\$/g, "$");
const android = new Map([...kotlin.matchAll(/Currency\("(\w+)", "((?:[^"\\]|\\.)*)", "((?:[^"\\]|\\.)*)"/g)].map((m) => [m[1], { name: str(m[2]), symbol: str(m[3]) }]));
const table = web.slice(web.indexOf("const CAT = {"), web.indexOf("const FLAG"));
const site = new Map([...table.matchAll(/\b([A-Z]{3,4}):\["((?:[^"\\]|\\.)*)",\s*(null|"(?:[^"\\]|\\.)*")\]/g)]
  .map((m) => [m[1], { name: m[2], symbol: m[3] === "null" ? null : m[3].slice(1, -1) }]));

// Web shows the ISO code (or its own symbol) where Android shows a symbol. Intentional.
const SYMBOL_DIFFERS = new Set([
  "ARS", "CHF", "CLP", "COP", "GHS", "IDR", "LKR", "MXN", "PKR", "SYP",
  "AED", "BDT", "BHD", "DZD", "IQD", "IRR", "JOD", "KWD", "LYD", "MAD", "OMR", "QAR", "SAR", "SDG", "TND", "YER",
]);
// Metals: web draws its own Au/Ag badge. Platinum and palladium are Android only for now.
const METALS_ONLY_ANDROID = new Set(["XPT", "XPD"]);
const METAL_SYMBOL_NULL = new Set(["XAU", "XAG"]);

test("the web table was found", () => {
  assert.ok(android.size > 150 && site.size > 140, `android ${android.size}, web ${site.size}`);
});

test("every currency has the same name on web and Android", () => {
  for (const [code, a] of android) {
    const w = site.get(code);
    if (!w) continue;
    assert.equal(w.name, a.name, `${code} name`);
  }
});

test("symbols match, except the listed intentional differences", () => {
  for (const [code, a] of android) {
    const w = site.get(code);
    if (!w || METAL_SYMBOL_NULL.has(code)) continue;
    if (SYMBOL_DIFFERS.has(code)) { assert.notEqual(w.symbol, a.symbol, `${code} is listed but no longer differs: remove it from the list`); continue; }
    assert.equal(w.symbol, a.symbol, `${code} symbol`);
  }
});

test("a currency missing on web must be on the metals list", () => {
  for (const code of android.keys()) {
    if (!site.has(code)) assert.ok(METALS_ONLY_ANDROID.has(code), `${code} is on Android but not on web`);
  }
  for (const code of site.keys()) assert.ok(android.has(code), `${code} is on web but not on Android`);
});
