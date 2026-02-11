document.addEventListener('DOMContentLoaded', () => {
    // --- Send Section Elements ---
    const dropZone = document.getElementById('drop-zone');
    const fileInput = document.getElementById('fileInput');
    const fileInfo = document.getElementById('file-info');
    const fileNameDisplay = document.getElementById('file-name');
    const clearFileBtn = document.getElementById('clearFile');
    const uploadBtn = document.getElementById('uploadBtn');
    const uploadResult = document.getElementById('uploadResult');
    const generatedCodeDisplay = document.getElementById('generatedCode');
    const copyBtn = document.getElementById('copyBtn');

    // --- Receive Section Elements ---
    const codeInput = document.getElementById('codeInput');
    const downloadBtn = document.getElementById('downloadBtn');
    const downloadMessage = document.getElementById('downloadMessage');

    let selectedFile = null;

    // --- Drag and Drop Logic ---
    dropZone.addEventListener('click', () => fileInput.click());

    dropZone.addEventListener('dragover', (e) => {
        e.preventDefault();
        dropZone.classList.add('drop-zone--over');
    });

    ['dragleave', 'dragend'].forEach(type => {
        dropZone.addEventListener(type, () => {
            dropZone.classList.remove('drop-zone--over');
        });
    });

    dropZone.addEventListener('drop', (e) => {
        e.preventDefault();
        dropZone.classList.remove('drop-zone--over');
        if (e.dataTransfer.files.length) {
            handleFiles(e.dataTransfer.files[0]);
        }
    });

    fileInput.addEventListener('change', (e) => {
        if (fileInput.files.length) {
            handleFiles(fileInput.files[0]);
        }
    });

    function handleFiles(file) {
        selectedFile = file;
        fileNameDisplay.textContent = file.name;
        dropZone.classList.add('hidden');
        fileInfo.classList.remove('hidden');
        uploadBtn.disabled = false;
        uploadResult.classList.add('hidden');
    }

    clearFileBtn.addEventListener('click', () => {
        selectedFile = null;
        fileInput.value = '';
        dropZone.classList.remove('hidden');
        fileInfo.classList.add('hidden');
        uploadBtn.disabled = true;
    });

    // --- Upload Logic ---
    uploadBtn.addEventListener('click', async () => {
        if (!selectedFile) return;

        uploadBtn.disabled = true;
        uploadBtn.innerHTML = '<i class="fas fa-spinner fa-spin"></i> Encrypting...';

        const emailInput = document.getElementById('emailInput').value;
        const whatsappInput = document.getElementById('whatsappInput').value;

        const formData = new FormData();
        formData.append('file', selectedFile);
        if (emailInput) {
            formData.append('email', emailInput);
        }
        if (whatsappInput) {
            formData.append('whatsapp', whatsappInput);
        }

        try {
            const response = await fetch('/api/files/upload', {
                method: 'POST',
                body: formData
            });

            if (!response.ok) throw new Error('Upload failed');

            const data = await response.json();
            const code = data.code;
            generatedCodeDisplay.textContent = code;
            uploadResult.classList.remove('hidden');

            // Show email sent confirmation
            const emailSentMsg = document.getElementById('emailSentMsg');
            if (emailInput && emailSentMsg) {
                emailSentMsg.classList.remove('hidden');
            }

            // --- WhatsApp Share Link ---
            const waShareContainer = document.getElementById('waShareContainer');
            const waShareBtn = document.getElementById('waShareBtn');
            if (waShareContainer && waShareBtn) {
                if (whatsappInput) {
                    const cleanPhone = whatsappInput.replace(/\D/g, '');
                    const siteUrl = window.location.origin;
                    const magicLink = `${siteUrl}/?code=${code}`;
                    const message = encodeURIComponent(`SafeShare: Your file access code for "${selectedFile.name}" is: ${code}\n\nDownload Link: ${magicLink}`);
                    waShareBtn.href = `https://wa.me/${cleanPhone}?text=${message}`;
                    waShareContainer.classList.remove('hidden');
                } else {
                    waShareContainer.classList.add('hidden');
                }
            }

            uploadBtn.innerHTML = '<i class="fas fa-check"></i> Uploaded';
        } catch (error) {
            alert('Error sending file: ' + error.message);
            uploadBtn.innerHTML = '<i class="fas fa-upload"></i> Encrypt & Upload';
            uploadBtn.disabled = false;
        }
    });

    // --- Copy Code Logic ---
    copyBtn.addEventListener('click', () => {
        const code = generatedCodeDisplay.textContent;
        navigator.clipboard.writeText(code).then(() => {
            const originalIcon = copyBtn.innerHTML;
            copyBtn.innerHTML = '<i class="fas fa-check"></i>';
            setTimeout(() => {
                copyBtn.innerHTML = originalIcon;
            }, 2000);
        });
    });

    // --- Receive Logic ---
    codeInput.addEventListener('input', () => {
        downloadBtn.disabled = codeInput.value.length !== 6;
        downloadMessage.classList.add('hidden');
    });

    downloadBtn.addEventListener('click', async () => {
        const code = codeInput.value;
        if (code.length !== 6) return;

        downloadBtn.disabled = true;
        downloadBtn.innerHTML = '<i class="fas fa-spinner fa-spin"></i> Decrypting...';

        try {
            const response = await fetch(`/api/files/download/${code}`);

            if (!response.ok) {
                const errorData = await response.json();
                throw new Error(errorData.error || 'Download failed');
            }

            const blob = await response.blob();
            const downloadUrl = window.URL.createObjectURL(blob);
            const a = document.createElement('a');
            a.href = downloadUrl;

            const disposition = response.headers.get('Content-Disposition');
            let filename = 'downloaded-file';
            if (disposition && disposition.indexOf('attachment') !== -1) {
                const filenameRegex = /filename[^;=\n]*=((['"]).*?\2|[^;\n]*)/;
                const matches = filenameRegex.exec(disposition);
                if (matches != null && matches[1]) {
                    filename = matches[1].replace(/['"]/g, '');
                }
            }

            a.download = filename;
            document.body.appendChild(a);
            a.click();
            window.URL.revokeObjectURL(downloadUrl);
            a.remove();

            downloadBtn.innerHTML = '<i class="fas fa-unlock"></i> Decrypt & Download';
            downloadBtn.disabled = false;
            downloadMessage.textContent = '';
            downloadMessage.classList.add('hidden');

        } catch (error) {
            downloadMessage.textContent = error.message;
            downloadMessage.classList.remove('hidden');
            downloadMessage.classList.add('error');
            downloadBtn.innerHTML = '<i class="fas fa-unlock"></i> Decrypt & Download';
            downloadBtn.disabled = false;
        }
    });

    // --- Magic Link Logic (Auto-fill from URL) ---
    const urlParams = new URLSearchParams(window.location.search);
    const urlCode = urlParams.get('code');
    if (urlCode && downloadCodeInput) {
        downloadCodeInput.value = urlCode;
        // The user just needs to click 'Download' now
    }
});
