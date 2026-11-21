/* Filas dinámicas de "Nueva venta" y "Nueva proforma".
   Los nombres de los campos son lineas[i].productoId y lineas[i].cantidad.
   El precio sale de data-precio del producto (solo para mostrar: el servidor vuelve a calcular). */
(function () {
    var cuerpo = document.getElementById('cuerpoLineas');
    if (!cuerpo) return;
    var totalEl = document.getElementById('totalDoc');
    var validarStock = cuerpo.getAttribute('data-validar-stock') === 'true';

    function fmt(n) {
        return n.toLocaleString('en-US', {minimumFractionDigits: 2, maximumFractionDigits: 2});
    }

    function datosProducto(tr) {
        var sel = tr.querySelector('.sel-producto');
        var op = sel.options[sel.selectedIndex];
        if (!op || !op.value) return {precio: 0, stock: null};
        return {
            precio: parseFloat(op.getAttribute('data-precio')) || 0,
            stock: parseInt(op.getAttribute('data-stock'), 10)
        };
    }

    // Renumera lineas[0], lineas[1]... para que Spring reciba la lista sin huecos
    function reindexar() {
        cuerpo.querySelectorAll('tr.fila').forEach(function (tr, i) {
            tr.querySelectorAll('[name]').forEach(function (el) {
                el.name = el.name.replace(/lineas\[\d+\]/, 'lineas[' + i + ']');
            });
        });
    }

    function recalcular() {
        var total = 0;
        cuerpo.querySelectorAll('tr.fila').forEach(function (tr) {
            var d = datosProducto(tr);
            var c = parseInt(tr.querySelector('.inp-cantidad').value, 10) || 0;
            var s = Math.round(c * d.precio * 100) / 100;
            tr.querySelector('.precio').textContent = fmt(d.precio);
            tr.querySelector('.sub').textContent = fmt(s);
            var aviso = tr.querySelector('.aviso-stock');
            if (aviso) {
                if (validarStock && d.stock !== null && c > d.stock) {
                    aviso.textContent = 'Solo hay ' + d.stock + ' en stock';
                } else {
                    aviso.textContent = '';
                }
            }
            total += s;
        });
        totalEl.textContent = fmt(total);
    }

    document.getElementById('btnAgregar').addEventListener('click', function () {
        var nueva = cuerpo.querySelector('tr.fila').cloneNode(true);
        nueva.querySelectorAll('.invalid-feedback').forEach(function (e) { e.remove(); });
        nueva.querySelectorAll('.is-invalid').forEach(function (e) { e.classList.remove('is-invalid'); });
        nueva.querySelector('select').selectedIndex = 0;
        nueva.querySelectorAll('input').forEach(function (i) { i.value = ''; });
        cuerpo.appendChild(nueva);
        reindexar();
        recalcular();
    });

    cuerpo.addEventListener('click', function (ev) {
        var btn = ev.target.closest('.btn-quitar');
        if (!btn) return;
        var tr = btn.closest('tr');
        if (cuerpo.querySelectorAll('tr.fila').length > 1) {
            tr.remove();
        } else {                       // siempre debe quedar una fila
            tr.querySelector('select').selectedIndex = 0;
            tr.querySelectorAll('input').forEach(function (i) { i.value = ''; });
        }
        reindexar();
        recalcular();
    });

    cuerpo.addEventListener('change', function (ev) {
        if (ev.target.classList.contains('sel-producto')) {
            var tr = ev.target.closest('tr');
            if (!tr.querySelector('.inp-cantidad').value) {
                tr.querySelector('.inp-cantidad').value = 1;
            }
        }
        recalcular();
    });
    cuerpo.addEventListener('input', recalcular);

    recalcular();
})();
