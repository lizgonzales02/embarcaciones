import { useEffect, useState } from 'react'
import './App.css'

const API = 'http://127.0.0.1:8000'

export default function App() {
  const [foto, setFoto] = useState(null)
  const [preview, setPreview] = useState('')
  const [resultado, setResultado] = useState(null)
  const [historial, setHistorial] = useState([])
  const [cargando, setCargando] = useState(false)
  const [clasificador, setClasificador] = useState('')
  const [apiError, setApiError] = useState('')

  useEffect(() => {
    Promise.all([
      fetch(`${API}/api/clasificaciones/`).then(r => {
        if (!r.ok) throw new Error('No se pudo cargar el historial.')
        return r.json()
      }),
      fetch(`${API}/api/health/`).then(r => {
        if (!r.ok) throw new Error('No se pudo consultar la API.')
        return r.json()
      }),
    ]).then(([items, health]) => {
      setHistorial(items)
      setClasificador(health.classifier)
      setApiError('')
    }).catch(error => setApiError(error.message))
  }, [])

  function seleccionar(e) {
    const file = e.target.files[0]
    if (!file) return
    setFoto(file)
    setPreview(URL.createObjectURL(file))
  }

  async function clasificar() {
    if (!foto) return
    setCargando(true)
    const form = new FormData()
    form.append('foto', foto)
    form.append('origen', 'web')
    try {
      const r = await fetch(`${API}/api/clasificaciones/`, { method: 'POST', body: form })
      const data = await r.json()
      if (!r.ok) throw new Error(data.detail || 'Error al clasificar')
      setResultado(data)
      setHistorial(v => [data, ...v])
      setApiError('')
    } catch (e) {
      setApiError(e.message)
    } finally {
      setCargando(false)
    }
  }

  return (
    <main className="app">
      <header><h1>Clasificador de embarcaciones</h1><p>Inteligencia Artificial para RíoRutas</p></header>
      <section className="card">
        <h2>Clasificar una foto</h2>
        {apiError && <p className="error">{apiError} Comprueba que Django esté iniciado en el puerto 8000.</p>}
        <label className="upload">
          <input type="file" accept="image/*" onChange={seleccionar} />
          {preview ? <img src={preview} alt="Vista previa" /> : <span>Elegir fotografía</span>}
        </label>
        <button onClick={clasificar} disabled={!foto || cargando}>{cargando ? 'Analizando...' : 'Clasificar'}</button>
        {resultado && <div className="result"><strong>{resultado.nombre}</strong><span>{resultado.confianza.toFixed(1)}% · {resultado.clasificador}</span></div>}
        {clasificador === 'demo_por_color' && <p className="warning">Modo demostración: entrena un modelo y guarda model.keras para obtener predicciones reales.</p>}
      </section>
      <section className="card">
        <h2>Historial</h2>
        {historial.length === 0 ? <p>Aún no hay clasificaciones.</p> :
          <table><thead><tr><th>Clase</th><th>Confianza</th><th>Origen</th><th>Clasificador</th></tr></thead>
          <tbody>{historial.map(x => <tr key={x.id}><td>{x.nombre}</td><td>{x.confianza.toFixed(1)}%</td><td>{x.origen}</td><td>{x.clasificador}</td></tr>)}</tbody></table>}
      </section>
    </main>
  )
}
