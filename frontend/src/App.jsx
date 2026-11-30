import { useEffect, useState } from 'react'
import './App.css'

const API = 'http://127.0.0.1:8000'

export default function App() {
  const [foto, setFoto] = useState(null)
  const [preview, setPreview] = useState('')
  const [resultado, setResultado] = useState(null)
  const [historial, setHistorial] = useState([])
  const [cargando, setCargando] = useState(false)

  useEffect(() => {
    fetch(`${API}/api/clasificaciones/`).then(r => r.json()).then(setHistorial).catch(() => {})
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
    } catch (e) {
      alert(e.message)
    } finally {
      setCargando(false)
    }
  }

  return (
    <main className="app">
      <header><h1>Clasificador de embarcaciones</h1><p>Inteligencia Artificial para RíoRutas</p></header>
      <section className="card">
        <h2>Clasificar una foto</h2>
        <label className="upload">
          <input type="file" accept="image/*" onChange={seleccionar} />
          {preview ? <img src={preview} alt="Vista previa" /> : <span>Elegir fotografía</span>}
        </label>
        <button onClick={clasificar} disabled={!foto || cargando}>{cargando ? 'Analizando...' : 'Clasificar'}</button>
        {resultado && <div className="result"><strong>{resultado.nombre}</strong><span>{resultado.confianza.toFixed(1)}% de confianza</span></div>}
      </section>
      <section className="card">
        <h2>Historial</h2>
        {historial.length === 0 ? <p>Aún no hay clasificaciones.</p> :
          <table><thead><tr><th>Clase</th><th>Confianza</th><th>Origen</th></tr></thead>
          <tbody>{historial.map(x => <tr key={x.id}><td>{x.nombre}</td><td>{x.confianza.toFixed(1)}%</td><td>{x.origen}</td></tr>)}</tbody></table>}
      </section>
    </main>
  )
}
