import React from 'react';
import { Link } from 'react-router-dom';

export default function Footer() {
  return (
    <footer className="site-footer">
      <div className="container">
        <div className="footer-grid">
          <div className="footer-col">
            <h4>Tổng đài hỗ trợ miễn phí</h4>
            <ul className="footer-list">
              <li>
                Mua hàng - bảo hành: <strong>1800 2099</strong> (7h30 - 22h00)
              </li>
              <li>
                Hỗ trợ kỹ thuật: <strong>1800 2098</strong> (8h00 - 21h00)
              </li>
              <li>
                Khiếu nại: <strong>1800 2097</strong> (8h00 - 21h30)
              </li>
            </ul>
            <div className="footer-pay-badges">
              <span className="pay-chip">COD</span>
              <span className="pay-chip">PayOS QR</span>
              <span className="pay-chip">VNPay</span>
              <span className="pay-chip">MoMo</span>
              <span className="pay-chip">Trả góp 0%</span>
            </div>
          </div>

          <div className="footer-col">
            <h4>Thông tin &amp; chính sách</h4>
            <ul className="footer-list">
              <li>
                <Link to="/">Mua hàng và thanh toán Online</Link>
              </li>
              <li>
                <Link to="/">Chính sách giao hàng nhanh 2 giờ</Link>
              </li>
              <li>
                <Link to="/orders">Tra cứu thông tin đơn hàng</Link>
              </li>
              <li>
                <Link to="/">Chính sách bảo hành chính hãng 12 tháng</Link>
              </li>
              <li>
                <Link to="/">Chính sách đổi trả trong 30 ngày</Link>
              </li>
            </ul>
          </div>

          <div className="footer-col">
            <h4>Dịch vụ &amp; ưu đãi</h4>
            <ul className="footer-list">
              <li>Ưu đãi thành viên Shop Mini</li>
              <li>
                Mã giảm 10%: <strong>SHOPMINI10</strong>
              </li>
              <li>
                Mã giảm 50K: <strong>GIAM50K</strong>
              </li>
              <li>Xuất hóa đơn VAT điện tử nhanh chóng</li>
              <li>Khách hàng doanh nghiệp (B2B)</li>
            </ul>
          </div>

          <div className="footer-col">
            <h4>Về Shop Mini</h4>
            <ul className="footer-list">
              <li>Nền tảng thương mại điện tử kiến trúc Microservices</li>
              <li>Spring Boot 3.4 · Java 21 · MySQL · Redis · RabbitMQ</li>
              <li>Giao diện React 18 · Vite · Nginx</li>
              <li>
                <Link to="/login">Đăng nhập tài khoản thành viên</Link>
              </li>
            </ul>
          </div>
        </div>
      </div>

      <div className="footer-bottom">
        <div className="container">
          © {new Date().getFullYear()} Shop Mini — Hệ thống bán lẻ công nghệ &amp; thời trang chính
          hãng. Giá niêm yết đã bao gồm VAT (VNĐ).
        </div>
      </div>
    </footer>
  );
}
