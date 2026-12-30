const caja = document.getElementById('caja');
const error = document.getElementById('error');
const form = document.getElementById('form');
const { idFisioterapeuta: fisio, fecha, horaInicio: hora } = form.elements;

async function llamar(ruta, body) {
  error.hidden = true;
  const r = await fetch(`/api/publico/${ruta}`, body &&
    { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) });
  const datos = await r.json().catch(() => ({}));
  if (!r.ok) throw new Error(Object.values(datos.errores ?? {}).join(' ') || datos.mensaje || 'No se pudo completar.');
  return datos;
}
const fallo = (e) => { error.textContent = e.message; error.hidden = false; };

function mostrar(r) {
  location.hash = r.token;
  caja.innerHTML = `<h2></h2><p></p><p>Guarda este enlace para ver o cancelar tu cita.</p>
    <button class="btn" id="copiar">Copiar enlace</button> <button class="btn btn--secundario" id="cancelar">Cancelar cita</button>`;
  caja.querySelector('h2').textContent = r.estado === 'CANCELADA' ? 'Cita cancelada'
    : r.estado === 'PENDIENTE' ? 'Cita por confirmar' : 'Tu cita';
  caja.querySelector('p').textContent = `${r.fecha.split('-').reverse().join('/')} a las ${r.horaInicio.slice(0, 5)} con ${r.fisioterapeuta}`;
  caja.querySelector('#copiar').onclick = (e) =>
    navigator.clipboard.writeText(location.href).then(() => { e.target.textContent = 'Copiado'; });
  const cancelar = caja.querySelector('#cancelar');
  cancelar.hidden = r.estado === 'CANCELADA';
  // Segundo clic para confirmar.
  cancelar.onclick = () => {
    if (cancelar.dataset.seguro) return llamar('reservas/cancelar', { token: r.token }).then(mostrar).catch(fallo);
    cancelar.dataset.seguro = '1';
    cancelar.textContent = 'Toca otra vez para cancelar';
  };
}

async function horas() {
  hora.innerHTML = '';
  if (!fisio.value || !fecha.value) return;
  const libres = await llamar(`horarios?idFisioterapeuta=${fisio.value}&fecha=${fecha.value}`);
  hora.innerHTML = libres.map((h) => `<option value="${h}">${h.slice(0, 5)}</option>`).join('');
  if (!libres.length) fallo(new Error('No hay horarios ese día. Elige otro.'));
}

form.onsubmit = async (e) => {
  e.preventDefault();
  const boton = form.querySelector('.btn');
  boton.disabled = true;
  try {
    const d = Object.fromEntries(new FormData(form));
    mostrar(await llamar('reservas', { ...d, aceptaAviso: true }));
  } catch (err) { fallo(err); } finally { boton.disabled = false; }
};
fisio.onchange = fecha.onchange = () => horas().catch(fallo);

const token = location.hash.slice(1);
if (token) {
  llamar('reservas/consulta', { token }).then(mostrar).catch((e) => { caja.hidden = true; fallo(e); });
} else {
  llamar('fisioterapeutas').then((lista) => {
    for (const f of lista) fisio.add(new Option(`${f.nombre} | ${f.especialidad}`, f.id));
  }).catch(fallo);
}
