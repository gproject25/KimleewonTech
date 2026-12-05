package com.kimleewontech.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * 화면(Thymeleaf 템플릿)만 돌려주는 컨트롤러.
 * 데이터는 각 화면의 JS가 /api/** REST API를 JWT로 호출해서 채웁니다.
 * (토큰이 브라우저 localStorage에 있어서 서버가 화면을 그릴 때는 로그인 여부를 모름 → 로그인 확인도 JS가 함)
 */
@Controller
public class ViewController {

	// 속성 : PortOne 결제창 설정 (공개돼도 되는 값)
	private final String storeId;
	private final String channelKey;

	public ViewController(
		@Value("${portone.store-id:}") String storeId,
		@Value("${portone.channel-key:}") String channelKey) {
		this.storeId = storeId;
		this.channelKey = channelKey;
	}

	@GetMapping("/")
	public String home() {
		return "redirect:/products";
	}

	// ---- 회원 (1, 2) ----
	@GetMapping("/signup")
	public String signup() {
		return "auth/signup";
	}

	@GetMapping("/login")
	public String login() {
		return "auth/login";
	}

	// ---- 상품 (3, 4) ----
	@GetMapping("/products")
	public String productList() {
		return "product/list";
	}

	@GetMapping("/products/{id}")
	public String productDetail(@PathVariable Long id, Model model) {
		model.addAttribute("id", id);
		return "product/detail";
	}

	// ---- 장바구니 · 주문 · 결제 (5, 6, 7, 8, 9, 11, 12, 14) ----
	@GetMapping("/cart")
	public String cart() {
		return "cart/cart";
	}

	@GetMapping("/checkout")
	public String checkout(Model model) {
		// 결제창(PortOne SDK)에 필요한 값
		model.addAttribute("storeId", storeId);
		model.addAttribute("channelKey", channelKey);
		return "order/checkout";
	}

	@GetMapping("/orders")
	public String orderList() {
		return "order/list";
	}

	@GetMapping("/orders/{id}")
	public String orderDetail(@PathVariable Long id, Model model) {
		model.addAttribute("id", id);
		return "order/detail";
	}

	// ---- 내 정보 (15, 16, 17) ----
	@GetMapping("/mypage")
	public String mypage() {
		return "user/mypage";
	}

	@GetMapping("/mypage/edit")
	public String mypageEdit() {
		return "user/edit";
	}

	// ---- 관리자 (A1 ~ A7) ----
	@GetMapping("/admin")
	public String admin() {
		return "redirect:/admin/dashboard";
	}

	@GetMapping("/admin/dashboard")
	public String adminDashboard() {
		return "admin/dashboard";
	}

	@GetMapping("/admin/orders")
	public String adminOrders() {
		return "admin/orders";
	}

	@GetMapping("/admin/users")
	public String adminUsers() {
		return "admin/users";
	}

	@GetMapping("/admin/stocks")
	public String adminStocks() {
		return "admin/stocks";
	}

	@GetMapping("/admin/products")
	public String adminProducts() {
		return "admin/products";
	}

	@GetMapping("/admin/products/new")
	public String adminProductNew() {
		return "admin/product-new";
	}

	@GetMapping("/admin/products/{id}/edit")
	public String adminProductEdit(@PathVariable Long id, Model model) {
		model.addAttribute("id", id);
		return "admin/product-edit";
	}

	@GetMapping("/admin/orders/{id}")
	public String adminOrderDetail(@PathVariable Long id, Model model) {
		model.addAttribute("id", id);
		return "admin/order-detail";
	}

	@GetMapping("/admin/products/{id}/status")
	public String adminProductStatus(@PathVariable Long id, Model model) {
		model.addAttribute("id", id);
		return "admin/product-status";
	}
}