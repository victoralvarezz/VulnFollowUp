"""Comprobaciones HTTPS en una base desechable inicializada con schema.sql y data.sql."""

import base64
import csv
import json
import os
import ssl
import sys
import threading
import time
import uuid
from concurrent.futures import ThreadPoolExecutor
from http.cookiejar import CookieJar
from pathlib import Path
from urllib.error import HTTPError
from urllib.parse import urlencode, urlsplit
from urllib.request import HTTPCookieProcessor, HTTPSHandler, Request, build_opener


ROOT = Path(__file__).resolve().parents[1]
RUTA = "/api/vulnerabilidades"


def comprobar(etiqueta, resultado, esperado):
    estado, cuerpo, cabeceras = resultado
    print(f"{etiqueta} -> HTTP {estado}")
    assert estado == esperado, f"{etiqueta}: se esperaba {esperado}, se obtuvo {estado}"
    return cuerpo, cabeceras


def leer_datos(nombre):
    return json.loads((ROOT / "data" / nombre).read_text(encoding="utf-8-sig"))


class Cliente:
    def __init__(self, base, contexto, rol=None):
        self.base = base
        self.cookiejar = CookieJar()
        self.opener = build_opener(HTTPSHandler(context=contexto), HTTPCookieProcessor(self.cookiejar))
        self.auth = {}
        self.csrf = {}
        if rol:
            credenciales = os.environ[f"PRUEBA_{rol}_USER"] + ":" + os.environ[f"PRUEBA_{rol}_PASSWORD"]
            self.auth["Authorization"] = "Basic " + base64.b64encode(credenciales.encode()).decode()

    def enviar(self, metodo, ruta, cuerpo=None, *, csrf=True, extra=None):
        cabeceras = self.auth.copy()
        if csrf:
            cabeceras.update(self.csrf)
        if extra:
            cabeceras.update(extra)
        datos = None
        if cuerpo is not None:
            cabeceras.setdefault("Content-Type", "application/json")
            datos = cuerpo if isinstance(cuerpo, bytes) else json.dumps(cuerpo).encode()
        peticion = Request(self.base + ruta, data=datos, headers=cabeceras, method=metodo)
        try:
            with self.opener.open(peticion, timeout=15) as respuesta:
                return respuesta.status, respuesta.read(), respuesta.headers
        except HTTPError as e:
            return e.code, e.read(), e.headers

    def obtener_csrf(self, rol):
        cuerpo, cabeceras = comprobar(f"CSRF {rol}", self.enviar("GET", "/api/auth/csrf"), 200)
        assert "no-store" in cabeceras["Cache-Control"]
        csrf = json.loads(cuerpo)
        cookie = next(c for c in self.cookiejar if c.name == "XSRF-TOKEN")
        flags = {clave.lower(): valor for clave, valor in cookie._rest.items()}
        assert cookie.secure and "httponly" in flags and flags.get("samesite") == "Strict"
        assert csrf["token"] != cookie.value
        self.csrf = {csrf["headerName"]: csrf["token"]}


def lista(cliente, filtros=None, estado=200):
    query = "?" + urlencode(filtros) if filtros else ""
    cuerpo, _ = comprobar(f"Filtro {filtros}" if filtros else "Listado",
                           cliente.enviar("GET", RUTA + query), estado)
    if estado == 200:
        return json.loads(cuerpo)


def demo_sin_version():
    compartido = {"titulo": "Inicial", "responsable": "Inicial"}
    barrera = threading.Barrier(2)

    def editar(cambio):
        copia = compartido.copy()
        copia.update(cambio)
        barrera.wait(timeout=5)
        compartido.update(copia)

    with ThreadPoolExecutor(max_workers=2) as pool:
        futuros = [pool.submit(editar, cambio) for cambio in
                   [{"titulo": "Cambio A"}, {"responsable": "Cambio B"}]]
        for futuro in futuros:
            futuro.result()
    assert list(compartido.values()).count("Inicial") == 1
    print("Sin version: se pierde una de las dos ediciones de la misma copia")


def probar_carrera(admin, analista, vulnerabilidad):
    ruta = f"{RUTA}/{vulnerabilidad['id']}"
    cuerpo, _ = comprobar("Detalle", admin.enviar("GET", ruta), 200)
    copia = json.loads(cuerpo)
    comprobar("Detalle inexistente", admin.enviar("GET", f"{RUTA}/2147483647"), 404)
    sin_version = {k: v for k, v in copia.items() if k != "version"}
    comprobar("PUT sin version", admin.enviar("PUT", ruta, sin_version), 400)
    cambios = [{"titulo": "Cambio A"}, {"responsable": "Cambio B"}]
    barrera = threading.Barrier(2)

    def editar(cliente, cambio):
        barrera.wait(timeout=5)
        return cliente.enviar("PUT", ruta, copia | cambio)

    with ThreadPoolExecutor(max_workers=2) as pool:
        a = pool.submit(editar, admin, cambios[0])
        b = pool.submit(editar, analista, cambios[1])
        respuestas = [a.result(), b.result()]

    estados = [r[0] for r in respuestas]
    print(f"Dos PUT simultaneos con la misma version -> HTTP {sorted(estados)}")
    assert sorted(estados) == [200, 409], estados
    cuerpo, _ = comprobar("Leer version nueva", admin.enviar("GET", ruta), 200)
    actual = json.loads(cuerpo)
    cuerpo, _ = comprobar("Reaplicar segundo cambio", admin.enviar("PUT", ruta, actual | cambios[estados.index(409)]), 200)
    final = json.loads(cuerpo)
    assert final["titulo"] == "Cambio A" and final["responsable"] == "Cambio B"
    assert final["version"] == copia["version"] + 2
    print("Con version: se conservan ambos cambios tras reaplicar el segundo")


def probar_importacion(admin, lector):
    error = leer_datos("vulnerabilidades_20_error.json")
    correcto = leer_datos("vulnerabilidades_20.json")
    comprobar("Preparar duplicado final", admin.enviar("POST", RUTA, error[-1]), 200)
    antes = lista(lector)
    ruta_cvss = "/api/valoraciones"
    cvss_antes, _ = comprobar("Valoraciones antes del lote", lector.enviar("GET", ruta_cvss), 200)
    cuerpo, _ = comprobar("Importar lote con duplicado en registro 20",
                           admin.enviar("POST", RUTA + "/importar", error), 400)
    assert "registro 20" in cuerpo.decode()
    assert sorted(lista(lector), key=lambda v: v["id"]) == sorted(antes, key=lambda v: v["id"]), (
        "El lote con error ha alterado las filas o los vinculos visibles"
    )
    cvss_rollback, _ = comprobar("Valoraciones tras el rollback", lector.enviar("GET", ruta_cvss), 200)
    assert {v["id"] for v in json.loads(cvss_antes)} == {v["id"] for v in json.loads(cvss_rollback)}

    cuerpo, _ = comprobar("Importar lote valido", admin.enviar("POST", RUTA + "/importar", correcto), 200)
    assert json.loads(cuerpo) == 20
    despues = lista(lector)
    ids_anteriores = {v["id"] for v in antes}
    nuevos = {v["codigo"]: v for v in despues if v["id"] not in ids_anteriores}
    assert len(despues) == len(antes) + 20
    assert set(nuevos) == {v["codigo"] for v in correcto}
    assert all([a["id"] for a in v["activos"]] == [1] for v in nuevos.values())
    cvss_despues, _ = comprobar("Valoraciones tras el lote correcto", lector.enviar("GET", ruta_cvss), 200)
    assert len(json.loads(cvss_despues)) == len(json.loads(cvss_antes)) + 20
    print("Importacion: persistieron 20 filas, 20 vinculos y 20 valoraciones tras el rollback anterior")


def probar_informes(admin, analista, lector):
    ruta = "/api/informes"
    comprobar("VIEWER solicita informe", lector.enviar("POST", ruta), 403)

    def solicitar(cliente):
        cuerpo, cabeceras = comprobar("Solicitar informe", cliente.enviar("POST", ruta), 202)
        informe = json.loads(cuerpo)
        assert informe["estado"] == "EN_COLA"
        assert cabeceras["Location"] == f"{ruta}/{informe['id']}"
        return cliente, cabeceras["Location"]

    with ThreadPoolExecutor(max_workers=2) as pool:
        informes = list(pool.map(solicitar, [admin, analista]))
    assert informes[0][1] != informes[1][1]
    comprobar("Otro usuario consulta informe", analista.enviar("GET", informes[0][1]), 404)
    filas = lista(lector)
    pendientes = {v["id"] for v in filas if v["estado"] in {"ABIERTA", "EN_PROCESO", "PENDIENTE_REMEDIACION"}}
    cuerpo, _ = comprobar("Valoraciones para contrastar CSV", lector.enviar("GET", "/api/valoraciones"), 200)
    criticas = {v["vulnerabilidad"]["id"] for v in json.loads(cuerpo) if v["severidad"] == "CRITICA"}
    for cliente, url in informes:
        limite = time.monotonic() + 15
        while time.monotonic() < limite:
            estado_http, cuerpo, _ = cliente.enviar("GET", url)
            assert estado_http == 200
            informe = json.loads(cuerpo)
            if informe["estado"] == "LISTO":
                csv_resultado = {fila["indicador"]: int(fila["total"])
                                 for fila in csv.DictReader(informe["csv"].splitlines())}
                assert csv_resultado == {"pendientes": len(pendientes), "criticas_pendientes": len(pendientes & criticas)}
                print("Informe LISTO: CSV y recuentos correctos")
                break
            assert informe["estado"] in {"EN_COLA", "PROCESANDO"}, informe["error"]
            time.sleep(0.25)
        else:
            raise AssertionError("El informe no termino en el plazo de prueba")


def probar_sesion(base, contexto):
    sesion = Cliente(base, contexto)
    login = "/api/auth/login"
    tipo = {"Content-Type": "application/x-www-form-urlencoded"}
    usuario = os.environ["PRUEBA_ANALYST_USER"]
    credenciales = urlencode({"username": usuario, "password": os.environ["PRUEBA_ANALYST_PASSWORD"]}).encode()
    sesion.obtener_csrf("anonimo para iniciar sesion")
    comprobar("Inicio de sesion sin CSRF", sesion.enviar("POST", login, credenciales, csrf=False, extra=tipo), 403)
    falso = urlencode({"username": usuario, "password": uuid.uuid4().hex}).encode()
    comprobar("Inicio de sesion con datos invalidos", sesion.enviar("POST", login, falso, extra=tipo), 401)
    comprobar("Inicio de sesion", sesion.enviar("POST", login, credenciales, extra=tipo), 204)
    cookie = next(c for c in sesion.cookiejar if c.name == "JSESSIONID")
    flags = {clave.lower(): valor for clave, valor in cookie._rest.items()}
    assert cookie.secure and "httponly" in flags and flags.get("samesite", "").lower() == "strict"
    cuerpo, _ = comprobar("Identidad por cookie de sesion", sesion.enviar("GET", login), 200)
    assert json.loads(cuerpo)["rol"] == "ANALYST"
    historial = RUTA + "/1/remediacion"
    nota = {"comentario": "Anotacion desde sesion de prueba"}
    comprobar("CSRF previo a la sesion", sesion.enviar("POST", historial, nota), 403)
    sesion.obtener_csrf("tras abrir la sesion")
    comprobar("Escritura con cookie de sesion", sesion.enviar("POST", historial, nota), 200)
    comprobar("Cerrar sesion", sesion.enviar("POST", "/api/auth/logout"), 204)
    comprobar("Identidad tras cerrar sesion", sesion.enviar("GET", login), 401)


def probar_entrega(admin, analista, lector):
    panel = "/api/dashboard/resumen"
    proveedor = "/api/proveedores/1/informe"
    informes = []
    for rol, cliente in zip(("ADMIN", "ANALYST", "VIEWER"), (admin, analista, lector)):
        cuerpo, _ = comprobar(f"Dashboard {rol}", cliente.enviar("GET", panel), 200)
        resumen = json.loads(cuerpo)
        assert resumen["total"] == sum(resumen["porEstado"].values()) == sum(resumen["porSeveridad"].values())
        assert set(resumen["porEstado"]) == {"ABIERTA", "PENDIENTE_REMEDIACION", "RESUELTA", "CERRADA"}
        assert resumen["porSeveridad"]["CRITICA"] > 0 and resumen["porSeveridad"]["SIN_VALORACION"] > 0
        cuerpo, _ = comprobar(f"Informe proveedor {rol}", cliente.enviar("GET", proveedor), 200)
        informes.append(json.loads(cuerpo))
    assert informes[0] == informes[1] == informes[2] and informes[0]["requiereRevision"]
    comprobar("Proveedor inexistente", lector.enviar("GET", "/api/proveedores/2147483647/informe"), 404)
    comprobar("Proveedor sin nombre", admin.enviar("POST", "/api/proveedores", {"id": 0}), 400)
    activo = {"id": 0, "nombre": "Activo segundo vinculo", "tipo": "SERVIDOR",
              "responsable": "Pruebas", "entorno": "PRUEBAS", "estado": "ACTIVO", "proveedor": {"id": 1}}
    cuerpo, _ = comprobar("Crear segundo activo del proveedor", analista.enviar("POST", "/api/activos", activo), 200)
    nuevo_activo = json.loads(cuerpo)["id"]
    cuerpo, _ = comprobar("Activos del proveedor", lector.enviar("GET", "/api/activos?proveedorId=1"), 200)
    assert {a["id"] for a in json.loads(cuerpo)}.issuperset({1, nuevo_activo})
    datos = {"codigo": "VUL-CICLO-" + uuid.uuid4().hex[:8], "titulo": "Ciclo de prueba",
             "descripcion": "Datos sinteticos", "fechaDeteccion": "2026-12-10", "fechaObjetivo": "2027-01-15",
             "referencias": "Referencia interna", "responsable": "Pruebas", "activosIds": [1, nuevo_activo]}
    comprobar("Alta sin activo", analista.enviar("POST", RUTA, datos | {"activosIds": []}), 400)
    comprobar("Fecha objetivo anterior", analista.enviar("POST", RUTA, datos | {"fechaObjetivo": "2026-12-01"}), 400)
    cuerpo, _ = comprobar("Alta abierta con plazo y referencias", analista.enviar("POST", RUTA, datos), 200)
    alta = json.loads(cuerpo)
    assert alta["estado"] == "ABIERTA" and alta["fechaObjetivo"] == "2027-01-15"
    detalle = f"{RUTA}/{alta['id']}"
    cvss = {"id": 0, "version": "3.1", "vector": "CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H",
            "puntuacion": 9.8, "severidad": "CRITICA", "fechaValoracion": "2026-12-10"}
    comprobar("Guardar CVSS en la ruta de detalle", analista.enviar("POST", detalle + "/valoraciones", cvss), 200)
    cuerpo, _ = comprobar("Leer CVSS en la ruta de detalle", lector.enviar("GET", detalle + "/valoraciones"), 200)
    assert len(json.loads(cuerpo)) == 1
    comprobar("CVSS 3.1 incompleto", analista.enviar("POST", detalle + "/valoraciones",
              cvss | {"vector": "CVSS:3.1/AV:N"}), 400)
    cvss_40 = cvss | {"version": "4.0", "vector": "CVSS:4.0/AV:N/AC:L/AT:N/PR:N/UI:N/VC:N/VI:N/VA:H/SC:N/SI:N/SA:N",
                      "puntuacion": 8.7, "severidad": "ALTA"}
    comprobar("CVSS 4.0 completo", analista.enviar("POST", detalle + "/valoraciones", cvss_40), 200)
    comprobar("CVSS 4.0 desordenado", analista.enviar("POST", detalle + "/valoraciones",
              cvss_40 | {"vector": cvss_40["vector"].replace("/AV:N/AC:L", "/AC:L/AV:N")}), 400)
    cuerpo, _ = comprobar("Informe sin duplicar la vulnerabilidad por sus activos", lector.enviar("GET", proveedor), 200)
    filas = [fila for fila in json.loads(cuerpo)["pendientes"] if fila["id"] == alta["id"]]
    assert len(filas) == 1 and filas[0]["fechaObjetivo"] == "2027-01-15" and filas[0]["severidad"] == "CRITICA"

    estado = detalle + "/estado"
    pendiente = {"version": alta["version"], "estado": "PENDIENTE_REMEDIACION", "comentario": "Asignada"}
    comprobar("VIEWER intenta transicion", lector.enviar("PATCH", estado, pendiente), 403)
    comprobar("ADMIN intenta transicion sin CSRF", admin.enviar("PATCH", estado, pendiente, csrf=False), 403)
    comprobar("No se puede pasar de abierta a cerrada", admin.enviar("PATCH", estado, pendiente | {"estado": "CERRADA"}), 400)
    cuerpo, _ = comprobar("ABIERTA a PENDIENTE", analista.enviar("PATCH", estado, pendiente), 200)
    actual = json.loads(cuerpo)
    assert actual["version"] == alta["version"] + 1
    comprobar("Transicion con version anterior", admin.enviar("PATCH", estado, pendiente | {"estado": "RESUELTA"}), 409)
    comprobar("Vinculos con version anterior", admin.enviar("PUT",
              f"{detalle}/activos?version={alta['version']}", [{"id": 1}]), 409)
    historial = detalle + "/remediacion"
    comprobar("Anotacion vacia", analista.enviar("POST", historial, {"comentario": "   "}), 400)
    comprobar("Anadir evidencia", analista.enviar("POST", historial, {"evidencia": "Referencia de verificacion"}), 200)
    cuerpo, _ = comprobar("PENDIENTE a RESUELTA", analista.enviar("PATCH", estado,
                           {"version": actual["version"], "estado": "RESUELTA"}), 200)
    cuerpo, _ = comprobar("RESUELTA a CERRADA", admin.enviar("PATCH", estado,
                           {"version": json.loads(cuerpo)["version"], "estado": "CERRADA"}), 200)
    assert json.loads(cuerpo)["estado"] == "CERRADA"
    cuerpo, _ = comprobar("Historial tras cierre", lector.enviar("GET", historial), 200)
    entradas = json.loads(cuerpo)
    assert [i["estadoNuevo"] for i in entradas] == ["PENDIENTE_REMEDIACION", None, "RESUELTA", "CERRADA"]
    assert entradas[1]["evidencia"] == "Referencia de verificacion"
    cuerpo, _ = comprobar("Dashboard refleja el cierre", lector.enviar("GET", panel), 200)
    assert json.loads(cuerpo)["porEstado"]["CERRADA"] == 1
    cuerpo, _ = comprobar("Informe excluye la vulnerabilidad cerrada", lector.enviar("GET", proveedor), 200)
    assert all(fila["id"] != alta["id"] for fila in json.loads(cuerpo)["pendientes"])


def cargar_inicial(cliente):
    rutas = ("/api/proveedores", "/api/activos", RUTA)
    for ruta in rutas:
        cuerpo, _ = comprobar(f"Comprobar base vacia {ruta}", cliente.enviar("GET", ruta), 200)
        assert json.loads(cuerpo) == [], "La carga inicial requiere un esquema nuevo, sin datos de ejemplo"
    cliente.obtener_csrf("ADMIN para carga inicial")
    proveedores = {}
    for proveedor in leer_datos("proveedores-iniciales.json"):
        cuerpo, _ = comprobar("Cargar proveedor", cliente.enviar("POST", rutas[0], proveedor), 200)
        proveedores[proveedor["nombre"]] = json.loads(cuerpo)["id"]
    activos = {}
    for activo in leer_datos("activos-iniciales.json"):
        proveedor = proveedores[activo.pop("proveedorNombre")]
        identificador = activo.pop("id")
        cuerpo, _ = comprobar("Cargar activo", cliente.enviar("POST", rutas[1],
                               activo | {"id": 0, "proveedor": {"id": proveedor}}), 200)
        activos[identificador] = json.loads(cuerpo)["id"]
    lote = leer_datos("vulnerabilidades_20.json")
    for fila in lote:
        fila["activosIds"] = [activos[identificador] for identificador in fila["activosIds"]]
    cuerpo, _ = comprobar("Cargar vulnerabilidades y valoraciones",
                           cliente.enviar("POST", RUTA + "/importar", lote), 200)
    assert json.loads(cuerpo) == len(lote)


def main():
    base = os.environ["PRUEBA_BASE_URL"].rstrip("/")
    url = urlsplit(base)
    if url.scheme != "https" or url.hostname not in {"localhost", "127.0.0.1"} or not url.port or url.port == 8443:
        raise SystemExit("Indica la URL HTTPS local de la instancia aislada en un puerto distinto de 8443")
    contexto = ssl.create_default_context(cafile=os.environ["PRUEBA_CA"])
    if sys.argv[1:] == ["--cargar-inicial"]:
        cargar_inicial(Cliente(base, contexto, "ADMIN"))
        return
    anonimo = Cliente(base, contexto)
    comprobar("Lectura sin autenticar", anonimo.enviar("GET", RUTA), 401)
    roles = ("ADMIN", "ANALYST", "VIEWER")
    clientes = [Cliente(base, contexto, rol) for rol in roles]
    for rol, cliente in zip(roles, clientes):
        cuerpo, _ = comprobar(f"Login {rol}", cliente.enviar("GET", "/api/auth/login"), 200)
        assert json.loads(cuerpo)["rol"] == rol
        cliente.obtener_csrf(rol)
    admin, analista, lector = clientes

    filas_semilla = lista(lector)
    assert [v["codigo"] for v in filas_semilla] == ["VUL-001"], "Usa una base desechable recién sembrada"
    prefijo = "VUL-TEST-" + uuid.uuid4().hex[:8]
    datos = {"codigo": prefijo, "titulo": "Prueba", "descripcion": "Datos sinteticos",
             "fechaDeteccion": "2026-12-10", "estado": "ABIERTA", "activosIds": [1]}

    comprobar("ADMIN sin cabecera CSRF", admin.enviar("POST", RUTA, datos, csrf=False), 403)
    comprobar("ADMIN con token invalido", admin.enviar("POST", RUTA, datos, extra={"X-XSRF-TOKEN": "incorrecto"}), 403)
    sin_cookie = Cliente(base, contexto, "ADMIN")
    comprobar("ADMIN con cabecera pero sin cookie", sin_cookie.enviar("POST", RUTA, datos, extra=admin.csrf), 403)
    comprobar("VIEWER con CSRF valido", lector.enviar("POST", RUTA, datos | {"codigo": prefijo + "-V"}), 403)
    comprobar("Vulnerabilidad sin fecha", admin.enviar("POST", RUTA, datos | {"fechaDeteccion": ""}), 400)
    comprobar("Formato JSON incorrecto", admin.enviar("POST", RUTA, b"{"), 400)
    cuerpo, _ = comprobar("Alta vulnerabilidad ADMIN", admin.enviar("POST", RUTA, datos), 200)
    objetivo = json.loads(cuerpo)
    comprobar("Alta vulnerabilidad ANALYST", analista.enviar("POST", RUTA, datos | {"codigo": prefijo + "-A"}), 200)
    cuerpo, _ = comprobar("ADMIN reutiliza el token valido", admin.enviar("POST", RUTA, datos), 400)
    assert "codigo ya existe" in cuerpo.decode()
    assert all(v["codigo"] != prefijo + "-V" for v in lista(lector))

    proveedor = "/api/proveedores"
    datos_proveedor = {"id": 0, "nombre": "Proveedor " + prefijo, "servicio": "Soporte", "criticidad": "ALTA"}
    for rol, cliente in zip(roles, clientes):
        comprobar(f"Lectura proveedor {rol}", cliente.enviar("GET", proveedor), 200)
    id_proveedor = None
    for rol, cliente in zip(roles, clientes):
        esperado = 200 if rol == "ADMIN" else 403
        cuerpo, _ = comprobar(f"Alta proveedor {rol}", cliente.enviar("POST", proveedor, datos_proveedor), esperado)
        if rol == "ADMIN":
            id_proveedor = json.loads(cuerpo)["id"]
    for rol, cliente in zip(roles, clientes):
        esperado = 200 if rol == "ADMIN" else 403
        comprobar(f"Edicion proveedor {rol}", cliente.enviar(
            "PUT", f"{proveedor}/{id_proveedor}", datos_proveedor | {"servicio": "Soporte actualizado"}), esperado)

    valoracion = {"id": 0, "vulnerabilidad": {"id": 1}, "version": "3.1",
                  "vector": "CVSS:3.1/AV:N/AC:H/PR:L/UI:R/S:U/C:L/I:L/A:N",
                  "puntuacion": 4.5, "severidad": "MEDIA", "fechaValoracion": "2026-12-10"}
    comprobar("CVSS inconsistente", admin.enviar("POST", "/api/valoraciones", valoracion | {"severidad": "CRITICA"}), 400)
    comprobar("Segunda valoracion de VUL-001", admin.enviar("POST", "/api/valoraciones", valoracion), 200)
    for filtros in [{"estado": " abierta "}, {"responsable": "Equipo de sistemas"}, {"activoId": 1},
                    {"severidad": "CRITICA"}, {"puntuacionMin": "9.8"}, {"puntuacionMax": "4.5"}]:
        coincidencias = lista(lector, filtros)
        esperado = {"VUL-001", prefijo, prefijo + "-A"} if {"activoId", "estado"} & filtros.keys() else {"VUL-001"}
        assert {v["codigo"] for v in coincidencias} == esperado
    combinados = {"estado": "ABIERTA", "responsable": "Equipo de sistemas", "activoId": 1,
                  "severidad": "CRITICA", "puntuacionMin": "9.8", "puntuacionMax": "9.8"}
    assert [v["codigo"] for v in lista(lector, combinados)] == ["VUL-001"]
    assert lista(lector, {"severidad": "CRITICA", "puntuacionMax": "5.0"}) == []
    assert lista(lector, {"activoId": 2147483647}) == []
    for filtros in [{"activoId": -1}, {"activoId": "abc"}, {"estado": "desconocido"},
                    {"severidad": "invalida"}, {"puntuacionMin": "10.1"},
                    {"puntuacionMin": 8, "puntuacionMax": 3}]:
        lista(lector, filtros, estado=400)

    demo_sin_version()
    probar_carrera(admin, analista, objetivo)
    probar_importacion(admin, lector)
    probar_informes(admin, analista, lector)
    probar_sesion(base, contexto)
    probar_entrega(admin, analista, lector)
    print("Todas las comprobaciones han pasado.")


if __name__ == "__main__":
    main()
