/*
 * Vista previa de las fotos elegidas, antes de subirlas (detalle de solicitud → "Agregar fotos").
 *
 * Al elegir archivos en un campo con data-vista-previa="ID", llena la lista con ese ID con una miniatura
 * por foto, su nombre y su tamaño, y marca las que no se van a aceptar (formato o tamaño).
 * Es solo ayuda visual: el servidor vuelve a validar todo al subir. Sin JavaScript la subida funciona igual,
 * solo que sin miniaturas.
 */
(function () {
    var MAX_BYTES = 10 * 1024 * 1024;
    var FORMATOS = ['image/jpeg', 'image/png', 'image/webp'];

    document.addEventListener('change', function (evento) {
        var campo = evento.target;
        var lista = campo.dataset && campo.dataset.vistaPrevia && document.getElementById(campo.dataset.vistaPrevia);
        if (!lista) {
            return;
        }
        // Liberar las miniaturas anteriores y vaciar la lista
        lista.querySelectorAll('img').forEach(function (img) { URL.revokeObjectURL(img.src); });
        lista.innerHTML = '';

        Array.from(campo.files).forEach(function (archivo) {
            var problema = FORMATOS.indexOf(archivo.type) < 0 ? 'no es JPG, PNG o WEBP'
                    : archivo.size > MAX_BYTES ? 'pesa más de 10 MB' : '';
            var item = document.createElement('li');
            if (problema) {
                item.className = 'con-problema';
            } else {
                var img = document.createElement('img');
                img.src = URL.createObjectURL(archivo);
                img.alt = '';
                item.appendChild(img);
            }
            var pie = document.createElement('span');
            pie.textContent = archivo.name + ' · ' + tamano(archivo.size) + (problema ? ' — ' + problema : '');
            item.appendChild(pie);
            lista.appendChild(item);
        });
    });

    function tamano(bytes) {
        return bytes < 1024 * 1024 ? Math.round(bytes / 1024) + ' KB' : (bytes / (1024 * 1024)).toFixed(1) + ' MB';
    }
})();
