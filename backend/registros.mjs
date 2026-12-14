import { timingSafeEqual } from "node:crypto";
import { mkdir, readFile, rename, unlink, writeFile } from "node:fs/promises";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";

export const rutaRegistros = "/api/v1/registros/sincronizar";
const limiteLote = 200;
const limiteBytes = 2 * 1024 * 1024;

class ErrorSolicitud extends Error {
  constructor(codigo, mensaje) {
    super(mensaje);
    this.codigo = codigo;
  }
}

function responder(res, codigo, datos) {
  res.writeHead(codigo).end(JSON.stringify(datos));
}

function cuentasDePrueba(host) {
  const configuracion = process.env.DAILYSYNC_SYNC_ACCOUNTS;
  if (!configuracion) {
    return new Map(host === "127.0.0.1" || host === "::1" || host === "localhost"
      ? [["usr_demo_01", "1234"]]
      : []);
  }
  const cuentas = JSON.parse(configuracion);
  if (!cuentas || typeof cuentas !== "object" || Array.isArray(cuentas)) {
    throw new Error("DAILYSYNC_SYNC_ACCOUNTS debe ser un objeto JSON");
  }
  const pares = Object.entries(cuentas);
  if (pares.some(([usuario, clave]) => !texto(usuario, 128) || usuario.includes(":") || !texto(clave, 256))) {
    throw new Error("DAILYSYNC_SYNC_ACCOUNTS contiene credenciales inválidas");
  }
  return new Map(pares);
}

function autenticar(req, cuentas) {
  const encabezado = req.headers.authorization;
  if (!encabezado?.startsWith("Basic ")) return null;
  const dato = Buffer.from(encabezado.slice(6), "base64").toString("utf8");
  const separador = dato.indexOf(":");
  if (separador < 1) return null;
  const usuario = dato.slice(0, separador);
  const claveConfigurada = cuentas.get(usuario);
  if (!claveConfigurada) return null;
  const esperada = Buffer.from(claveConfigurada);
  const recibida = Buffer.from(dato.slice(separador + 1));
  return recibida.length === esperada.length && timingSafeEqual(recibida, esperada) ? usuario : null;
}

async function leerLote(req) {
  let longitud = 0;
  const fragmentos = [];
  for await (const fragmento of req) {
    longitud += fragmento.length;
    if (longitud > limiteBytes) throw new ErrorSolicitud(413, "El lote es demasiado grande");
    fragmentos.push(fragmento);
  }
  try {
    const { versiones } = JSON.parse(Buffer.concat(fragmentos).toString("utf8"));
    if (!Array.isArray(versiones) || versiones.length > limiteLote || !versiones.every(versionValida)) {
      throw new Error();
    }
    return versiones;
  } catch {
    throw new ErrorSolicitud(400, "Lote de versiones inválido");
  }
}

const entero = (valor, min, max) => Number.isSafeInteger(valor) && valor >= min && valor <= max;
const texto = (valor, max, vacio = false) =>
  typeof valor === "string" && valor.length <= max && (vacio || valor.trim() !== "");

function fechaValida(fechaHora) {
  const iso = fechaHora.replace(" ", "T") + (fechaHora.length === 19 ? ".000Z" : "Z");
  const convertido = new Date(iso);
  return Number.isFinite(convertido.getTime()) && convertido.toISOString() === iso;
}

function versionValida(v) {
  if (!v || !texto(v.id, 128) || !/^[\w-]+$/.test(v.id) ||
      !/^\d{4}-\d{2}-\d{2}$/.test(v.dia) ||
      !/^\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}(\.\d{3})?$/.test(v.fechaHora) ||
      !v.fechaHora.startsWith(v.dia + " ") || !fechaValida(v.fechaHora) ||
      !entero(v.modificadoEn, 1, Number.MAX_SAFE_INTEGER) ||
      typeof v.eliminado !== "boolean" || !entero(v.escala, 1, 2)) return false;
  const maximo = v.escala === 1 ? 10 : 4;
  if (v.ambito === "neurodesarrollo") {
    const d = v.neuro;
    return !!d && v.adicciones == null && (d.tipo == null || ["rutina", "organizacion_tareas", "sobrecarga"].includes(d.tipo)) &&
      texto(d.actividad, limiteBytes) && texto(d.entorno, limiteBytes, true) &&
      entero(d.sobrecarga, 0, maximo) && entero(d.estrategiaId, 1, 7) && entero(d.utilidad, v.escala === 1 ? -1 : 0, v.escala === 1 ? 10 : 6);
  }
  if (v.ambito === "adicciones") {
    const d = v.adicciones;
    return !!d && v.neuro == null && entero(d.impulso, 0, maximo) &&
      texto(d.desencadenante, limiteBytes, true) && entero(d.accionId, 1, 6) &&
      (d.otraAccion == null || texto(d.otraAccion, limiteBytes)) && texto(d.objetivo, limiteBytes);
  }
  return false;
}

export function crearSincronizacion(host) {
  const cuentas = cuentasDePrueba(host);
  const archivo = process.env.DAILYSYNC_SYNC_FILE
    ? resolve(process.env.DAILYSYNC_SYNC_FILE)
    : fileURLToPath(new URL("./.sync/registros.json", import.meta.url));
  let cola = Promise.resolve();

  async function intercambiar(usuario, nuevas) {
    const trabajo = cola.then(async () => {
      const contenido = await readFile(archivo, "utf8").catch((error) => {
        if (error.code === "ENOENT") return "{}";
        throw error;
      });
      const base = new Map(Object.entries(JSON.parse(contenido)));
      const versiones = new Map((base.get(usuario) ?? []).map((version) => [version.id, version]));
      let huboCambios = false;
      for (const version of nuevas) {
        if (!versiones.has(version.id)) {
          versiones.set(version.id, version);
          huboCambios = true;
        }
      }
      const resultado = [...versiones.values()];
      if (huboCambios) {
        base.set(usuario, resultado);
        await mkdir(dirname(archivo), { recursive: true, mode: 0o700 });
        const temporal = archivo + ".tmp";
        await writeFile(temporal, JSON.stringify(Object.fromEntries(base)), { mode: 0o600 });
        try {
          await rename(temporal, archivo);
        } catch (error) {
          await unlink(temporal).catch(() => {});
          throw error;
        }
      }
      return resultado;
    });
    cola = trabajo.catch(() => {});
    return trabajo;
  }

  return async (req, res) => {
    if (req.method !== "POST") {
      res.setHeader("Allow", "POST");
      responder(res, 405, { error: "Método no permitido" });
      return;
    }
    const usuario = autenticar(req, cuentas);
    if (!usuario) {
      responder(res, 401, { error: "Cuenta de sincronización no autorizada" });
      return;
    }
    try {
      const versiones = await intercambiar(usuario, await leerLote(req));
      responder(res, 200, { versiones });
    } catch (error) {
      if (error instanceof ErrorSolicitud) {
        responder(res, error.codigo, { error: error.message });
      } else {
        console.error("No se pudo sincronizar el historial sintético", error.code ?? error.name);
        responder(res, 500, { error: "Sincronización no disponible" });
      }
    }
  };
}
