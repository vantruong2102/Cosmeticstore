/* Tiện ích cho trang bán hàng. Số tiền ở đây chỉ để hiển thị; máy chủ luôn tính lại khi xác nhận. */
document.addEventListener('DOMContentLoaded', () => {
    const scrollKey = 'pos-scroll';
    const storage = {
        read() { try { return sessionStorage.getItem(scrollKey); } catch { return null; } },
        write(value) { try { sessionStorage.setItem(scrollKey, value); } catch { /* Trình duyệt chặn lưu trữ. */ } },
        clear() { try { sessionStorage.removeItem(scrollKey); } catch { /* Trình duyệt chặn lưu trữ. */ } }
    };

    // Giữ vị trí cuộn sau khi trang tải lại do thêm hoặc sửa giỏ hàng.
    const savedScroll = storage.read();
    if (savedScroll !== null) {
        window.scrollTo({ top: Number(savedScroll), behavior: 'instant' });
        storage.clear();
    }
    document.querySelectorAll('form[data-keep-scroll]').forEach((form) => {
        form.addEventListener('submit', () => storage.write(String(window.scrollY)));
    });
    document.querySelectorAll('[data-submit-on-change]').forEach((input) => {
        input.addEventListener('change', () => input.form.requestSubmit());
    });

    const checkout = document.getElementById('checkout');
    if (!checkout) return;
    const total = Number(checkout.dataset.total);
    const cash = document.getElementById('cashReceived');
    const change = document.getElementById('cashChange');
    const options = document.getElementById('cashOptions');
    const money = new Intl.NumberFormat('vi-VN');

    const showChange = () => {
        const missing = cash.value === '';
        const difference = Number(cash.value) - total;
        change.classList.toggle('cash-change-short', !missing && difference < 0);
        change.textContent = missing ? ''
            : difference < 0 ? `Còn thiếu ${money.format(-difference)} ₫`
            : `Tiền thối: ${money.format(difference)} ₫`;
    };

    // Gợi ý số tiền vừa đủ và các mức làm tròn lên theo mệnh giá thường gặp.
    const amounts = new Set([total, ...[50000, 100000, 500000].map((note) => Math.ceil(total / note) * note)]);
    amounts.forEach((amount) => {
        const button = document.createElement('button');
        button.type = 'button';
        button.textContent = amount === total ? 'Đưa vừa đủ' : `${money.format(amount)} ₫`;
        button.addEventListener('click', () => { cash.value = amount; showChange(); });
        options.append(button);
    });
    cash.addEventListener('input', showChange);
    checkout.addEventListener('submit', () => { checkout.querySelector('button[type="submit"]').disabled = true; });
});
