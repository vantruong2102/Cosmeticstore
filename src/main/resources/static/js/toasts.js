document.addEventListener('DOMContentLoaded', () => {
    document.querySelectorAll('.app-toast').forEach((toast) => {
        const dismiss = () => {
            if (toast.classList.contains('app-toast-hiding')) return;
            toast.classList.add('app-toast-hiding');
            window.setTimeout(() => toast.remove(), 250);
        };
        toast.querySelector('.app-toast-close')?.addEventListener('click', dismiss);
        window.setTimeout(dismiss, 4500);
    });
});
