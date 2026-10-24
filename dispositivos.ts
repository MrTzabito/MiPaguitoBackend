// ===== SERVICIOS DE DISPOSITIVOS =====

const API_BASE = '/api';

// 1️⃣ Vincular un dispositivo
async function vincularDispositivo(nombre: string, celularEnmascarado?: string, titularCuenta?: string) {
  const token = localStorage.getItem('accessToken');

  const respuesta = await fetch(`${API_BASE}/dispositivos`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${token}`
    },
    body: JSON.stringify({
      nombre,
      celularEnmascarado,
      titularCuenta
    })
  });

  if (!respuesta.ok) {
    throw new Error('Error al vincular dispositivo');
  }

  const data = await respuesta.json();
  // ⚠️ GUARDA ESTE TOKEN EN UN LUGAR SEGURO
  localStorage.setItem('dispositivoToken', data.token);
  return data;
}

// 2️⃣ Listar dispositivos
async function listarDispositivos() {
  const token = localStorage.getItem('accessToken');

  const respuesta = await fetch(`${API_BASE}/dispositivos`, {
    headers: {
      'Authorization': `Bearer ${token}`
    }
  });

  if (!respuesta.ok) {
    throw new Error('Error al listar dispositivos');
  }

  return await respuesta.json();
}

// 3️⃣ Enviar un pago
async function enviarPago(nombrePagador: string, codigoSeguridad: string, monto: number) {
  const dispositivoToken = localStorage.getItem('dispositivoToken');

  if (!dispositivoToken) {
    throw new Error('Dispositivo no vinculado. Primero debes vincular un dispositivo.');
  }

  const respuesta = await fetch(`${API_BASE}/ingesta/pagos`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'X-Dispositivo-Token': dispositivoToken
    },
    body: JSON.stringify({
      idExterno: `PAGO_${Date.now()}`,
      nombrePagador,
      codigoSeguridad,
      monto,
      fecha: new Date().toISOString()
    })
  });

  if (!respuesta.ok) {
    throw new Error('Error al enviar pago');
  }

  return await respuesta.json();
}

// 4️⃣ Desvincular un dispositivo
async function desvincularDispositivo(dispositivoId: number) {
  const token = localStorage.getItem('accessToken');

  const respuesta = await fetch(`${API_BASE}/dispositivos/${dispositivoId}`, {
    method: 'DELETE',
    headers: {
      'Authorization': `Bearer ${token}`
    }
  });

  if (!respuesta.ok) {
    throw new Error('Error al desvincular dispositivo');
  }

  localStorage.removeItem('dispositivoToken');
  return true;
}

// ===== EJEMPLO DE USO =====
/*
// 1. Vincular dispositivo
const dispositivo = await vincularDispositivo(
  'Mi iPhone',
  '+51 913862963',
  'Juan Pérez'
);
console.log('Token del dispositivo:', dispositivo.token);

// 2. Listar dispositivos
const dispositivos = await listarDispositivos();
console.log('Mis dispositivos:', dispositivos);

// 3. Enviar un pago
const pago = await enviarPago('Cliente Juan', '123', 150.50);
console.log('Pago registrado:', pago);

// 4. Desvincular
await desvincularDispositivo(1);
*/

export {
  vincularDispositivo,
  listarDispositivos,
  enviarPago,
  desvincularDispositivo
};
