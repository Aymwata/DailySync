import { test } from "node:test";
import assert from "node:assert/strict";
import { createServer } from "node:http";
import { mkdtempSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { abrirCatalogo, rutaCatalogo } from "./dbt.mjs";

const datos = { nombre: "Prueba", modulo: "Módulo", resumen: "Resumen", pasos: ["Uno", "Dos"] };

async function servidor(t, archivo, clave = "prueba") {
  const catalogo = abrirCatalogo(archivo, clave);
  const server = createServer(catalogo.atender);
  await new Promise(resolve => server.listen(0, "127.0.0.1", resolve));
  t.after(() => {
    server.close();
    catalogo.cerrar();
  });
  return (method, ruta = "", body, token = "prueba") =>
    fetch("http://127.0.0.1:" + server.address().port + rutaCatalogo + ruta, {
      method, headers: { Authorization: "Bearer " + token, "Content-Type": "application/json" },
      body: JSON.stringify(body)
    });
}

test("CRUD con identificadores estables y persistencia incluso sin habilidades", async t => {
  const carpeta = mkdtempSync(join(tmpdir(), "dbt-"));
  t.after(() => rmSync(carpeta, { recursive: true, force: true }));
  const ruta = join(carpeta, "test.sqlite");
  let id;
  await t.test("crear y modificar", async t => {
    const api = await servidor(t, ruta);
    const originales = await (await api("GET")).json();
    assert.ok(originales.length);
    const alta = await api("POST", "", datos);
    assert.equal(alta.status, 201);
    id = (await alta.json()).id;
    assert.equal(alta.headers.get("location"), rutaCatalogo + "/" + id);
    assert.deepEqual(await (await api("GET", "/" + id)).json(), { id, ...datos });
    const cambio = await api("PUT", "/" + id, { ...datos, nombre: "Editada" });
    assert.deepEqual(await cambio.json(), { id, ...datos, nombre: "Editada" });
  });
  await t.test("reabrir y eliminar", async t => {
    const api = await servidor(t, ruta);
    const lista = await (await api("GET")).json();
    assert.equal(lista.find(h => h.id === id).nombre, "Editada");
    for (const h of lista) assert.equal((await api("DELETE", "/" + h.id)).status, 204);
    for (const metodo of ["GET", "DELETE", "PUT"]) {
      assert.equal((await api(metodo, "/" + id, metodo === "PUT" ? datos : undefined)).status, 404);
    }
  });
  await t.test("el catálogo vacío persiste y los ID no se reciclan", async t => {
    const api = await servidor(t, ruta);
    assert.deepEqual(await (await api("GET")).json(), []);
    assert.ok((await (await api("POST", "", datos)).json()).id > id);
  });
});

test("rechaza escrituras sin permiso, datos inválidos y métodos incorrectos", async t => {
  const api = await servidor(t, ":memory:");
  const antes = await (await api("GET")).json();
  assert.equal((await api("DELETE", "/1", undefined, "incorrecta")).status, 401);
  assert.equal((await api("PUT", "/1", { ...datos, pasos: [] })).status, 400);
  assert.equal((await api("POST", "", { ...datos, id: 1 })).status, 400);
  assert.equal((await api("DELETE")).status, 405);
  assert.deepEqual(await (await api("GET")).json(), antes);
  const lectura = await servidor(t, ":memory:", "");
  assert.equal((await lectura("POST", "", datos)).status, 403);
});
