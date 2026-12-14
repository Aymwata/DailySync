import { timingSafeEqual } from "node:crypto";
import { mkdirSync, readFileSync } from "node:fs";
import { dirname } from "node:path";
import { DatabaseSync } from "node:sqlite";
import { fileURLToPath } from "node:url";

export const rutaCatalogo = "/api/v1/catalogos/dbt";
const archivo = fileURLToPath(new URL("./.sync/catalogo.sqlite", import.meta.url));
const semilla = new URL("../app/src/main/assets/catalogo_dbt.json", import.meta.url);

class SolicitudInvalida extends Error {
  constructor(status, mensaje) {
    super(mensaje);
    this.status = status;
  }
}

function validar(datos) {
  const texto = (valor, limite) => typeof valor === "string" && valor.trim() &&
    valor.length <= limite && !/[\r\n\0]/.test(valor);
  if (!texto(datos?.nombre, 120) || !texto(datos.modulo, 100) || !texto(datos.resumen, 2000) ||
      !Array.isArray(datos.pasos) || datos.pasos.length < 1 || datos.pasos.length > 30 ||
      !datos.pasos.every(p => texto(p, 1000)) ||
      Object.keys(datos).some(k => !["nombre", "modulo", "resumen", "pasos"].includes(k))) {
    throw new SolicitudInvalida(400, "Se requieren nombre, módulo, resumen y entre 1 y 30 pasos válidos.");
  }
  return [datos.nombre.trim(), datos.modulo.trim(), datos.resumen.trim(),
    JSON.stringify(datos.pasos.map(p => p.trim()))];
}

async function leer(req) {
  if (req.headers["content-type"]?.split(";")[0].trim().toLowerCase() !== "application/json") {
    throw new SolicitudInvalida(415, "Usa application/json.");
  }
  let bytes = 0;
  const partes = [];
  for await (const parte of req) {
    bytes += parte.length;
    if (bytes > 256 * 1024) throw new SolicitudInvalida(413, "Solicitud demasiado grande.");
    partes.push(parte);
  }
  let datos;
  try {
    datos = JSON.parse(Buffer.concat(partes).toString("utf8"));
  } catch {
    throw new SolicitudInvalida(400, "JSON inválido.");
  }
  return validar(datos);
}

function habilidad(fila) {
  return { ...fila, pasos: JSON.parse(fila.pasos) };
}

export function abrirCatalogo(ruta = process.env.DAILYSYNC_DBT_FILE || archivo,
                              clave = process.env.DAILYSYNC_DBT_TOKEN) {
  mkdirSync(dirname(ruta), { recursive: true });
  const db = new DatabaseSync(ruta);
  db.exec("BEGIN IMMEDIATE");
  try {
    if (!db.prepare("SELECT 1 FROM sqlite_master WHERE type='table' AND name='habilidades'").get()) {
      db.exec("CREATE TABLE habilidades (id INTEGER PRIMARY KEY AUTOINCREMENT CHECK(id BETWEEN 1 AND 2147483647), nombre TEXT NOT NULL, modulo TEXT NOT NULL, resumen TEXT NOT NULL, pasos TEXT NOT NULL)");
      const insertar = db.prepare("INSERT INTO habilidades VALUES (?, ?, ?, ?, ?)");
      for (const { id, ...datos } of JSON.parse(readFileSync(semilla, "utf8"))) {
        insertar.run(id, ...validar(datos));
      }
    }
    db.exec("COMMIT");
  } catch (error) {
    db.exec("ROLLBACK");
    db.close();
    throw error;
  }

  const listar = db.prepare("SELECT * FROM habilidades ORDER BY id");
  const buscar = db.prepare("SELECT * FROM habilidades WHERE id = ?");
  const crear = db.prepare("INSERT INTO habilidades (nombre, modulo, resumen, pasos) VALUES (?, ?, ?, ?) RETURNING *");
  const editar = db.prepare("UPDATE habilidades SET nombre=?, modulo=?, resumen=?, pasos=? WHERE id=? RETURNING *");
  const borrar = db.prepare("DELETE FROM habilidades WHERE id=?");
  const esperado = clave?.trim() ? Buffer.from("Bearer " + clave.trim()) : null;

  async function atender(req, res) {
    const enviar = (status, datos) => res.writeHead(status).end(JSON.stringify(datos));
    const segmento = req.url.split("?")[0].slice(rutaCatalogo.length);
    const individual = segmento !== "";
    if (individual && !/^\/[1-9]\d{0,9}$/.test(segmento)) return enviar(404, { error: "Ruta inválida." });
    const id = Number(segmento.slice(1));
    const metodos = individual ? ["GET", "PUT", "DELETE"] : ["GET", "POST"];
    if (!metodos.includes(req.method)) {
      res.setHeader("Allow", metodos.join(", "));
      return enviar(405, { error: "Método no permitido." });
    }
    try {
      if (req.method !== "GET") {
        if (!esperado) return enviar(403, { error: "Administración deshabilitada." });
        const recibido = Buffer.from(req.headers.authorization || "");
        if (recibido.length !== esperado.length || !timingSafeEqual(recibido, esperado)) {
          res.setHeader("WWW-Authenticate", "Bearer");
          return enviar(401, { error: "Clave de administración inválida." });
        }
      }
      if (req.method === "GET" && !individual) return enviar(200, listar.all().map(habilidad));
      if (req.method === "POST") {
        const fila = crear.get(...await leer(req));
        res.setHeader("Location", rutaCatalogo + "/" + fila.id);
        return enviar(201, habilidad(fila));
      }
      if (req.method === "DELETE") {
        if (borrar.run(id).changes) return enviar(204);
      } else {
        const fila = req.method === "GET" ? buscar.get(id) : editar.get(...await leer(req), id);
        if (fila) return enviar(200, habilidad(fila));
      }
      return enviar(404, { error: "Habilidad inexistente." });
    } catch (error) {
      if (error instanceof SolicitudInvalida) return enviar(error.status, { error: error.message });
      console.error("Error de catálogo DBT", error.code ?? error.name);
      return enviar(500, { error: "No se pudo procesar la habilidad." });
    }
  }

  return { atender, cerrar: () => db.close() };
}
