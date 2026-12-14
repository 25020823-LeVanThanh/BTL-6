package com.auctionuet.server.bootstrap;

import com.auctionuet.server.model.Account;
import com.auctionuet.server.model.Admin;
import com.auctionuet.server.model.Auction;
import com.auctionuet.server.model.BidTransaction;
import com.auctionuet.server.model.Bidder;
import com.auctionuet.server.model.Category;
import com.auctionuet.server.model.Product;
import com.auctionuet.server.model.Role;
import com.auctionuet.server.model.Seller;
import com.auctionuet.server.model.User;
import com.auctionuet.server.model.Wallet;
import com.auctionuet.server.repository.AuctionRepository;
import com.auctionuet.server.repository.CategoryRepository;
import com.auctionuet.server.repository.ProductRepository;
import com.auctionuet.server.repository.TransactionRepository;
import com.auctionuet.server.repository.UserRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Một lần: đổ data/*.json cũ sang MySQL rồi đánh dấu đã migrate.
 */
@Component
@Order(1)
public class JsonToMysqlMigrator implements ApplicationRunner {
	private static final Path DATA = Path.of("data");
	private static final Path MARKER = DATA.resolve(".migrated-to-mysql");

	private final ObjectMapper mapper = new ObjectMapper()
			.registerModule(new JavaTimeModule());
	private final UserRepository users;
	private final CategoryRepository categories;
	private final ProductRepository products;
	private final AuctionRepository auctions;
	private final TransactionRepository transactions;

	public JsonToMysqlMigrator(
			UserRepository users,
			CategoryRepository categories,
			ProductRepository products,
			AuctionRepository auctions,
			TransactionRepository transactions) {
		this.users = users;
		this.categories = categories;
		this.products = products;
		this.auctions = auctions;
		this.transactions = transactions;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) throws Exception {
		if (Files.exists(MARKER) || !Files.isDirectory(DATA)) {
			return;
		}
		if (!hasAnyJson()) {
			Files.writeString(MARKER, "no-json");
			return;
		}
		importUsers();
		importCategories();
		importProducts();
		importAuctions();
		importTransactions();
		archiveJsonFiles();
		Files.writeString(MARKER, "ok");
		System.out.println("Đã migrate data/*.json sang MySQL (DataGrip).");
	}

	private boolean hasAnyJson() {
		return Files.exists(DATA.resolve("users.json"))
				|| Files.exists(DATA.resolve("products.json"))
				|| Files.exists(DATA.resolve("categories.json"));
	}

	private void importUsers() throws Exception {
		Path file = DATA.resolve("users.json");
		if (!Files.exists(file)) {
			return;
		}
		for (JsonNode node : mapper.readTree(file.toFile())) {
			String id = text(node, "id");
			if (id == null || users.findById(id).isPresent()) {
				continue;
			}
			String username = node.path("account").path("username").asText(null);
			if (username != null && users.findByUsername(username).isPresent()) {
				continue;
			}
			users.save(toUser(node));
		}
	}

	private User toUser(JsonNode node) throws Exception {
		Role role = Role.valueOf(text(node, "role"));
		Account account = mapper.treeToValue(node.get("account"), Account.class);
		Wallet wallet = mapper.treeToValue(node.get("wallet"), Wallet.class);
		String id = text(node, "id");
		String fullName = text(node, "fullName");
		String email = text(node, "email");
		User user = switch (role) {
			case ADMIN -> new Admin(id, fullName, email, account);
			case SELLER -> new Seller(id, fullName, email, account, text(node, "bankAccountNumber"));
			case BIDDER -> new Bidder(id, fullName, email, account, text(node, "shippingAddress"));
		};
		if (wallet != null) {
			user.setWallet(wallet);
		}
		return user;
	}

	private void importCategories() throws Exception {
		List<Category> list = readList("categories.json", new TypeReference<>() {});
		for (Category category : list) {
			if (category.getId() != null && categories.findById(category.getId()).isPresent()) {
				continue;
			}
			if (categories.findByName(category.getName()).isPresent()) {
				continue;
			}
			categories.save(category);
		}
	}

	private void importProducts() throws Exception {
		List<Product> list = readList("products.json", new TypeReference<>() {});
		for (Product product : list) {
			if (product.getId() != null && products.findById(product.getId()).isPresent()) {
				continue;
			}
			attachManagedRefs(product);
			products.save(product);
		}
	}

	private void attachManagedRefs(Product product) {
		User seller = users.findById(product.getSeller().getId())
				.orElseThrow(() -> new IllegalStateException("Thiếu seller " + product.getSeller().getId()));
		product.setSeller(seller);
		Category category = resolveCategory(product.getCategory());
		product.setCategory(category);
	}

	private Category resolveCategory(Category raw) {
		if (raw.getId() != null) {
			var byId = categories.findById(raw.getId());
			if (byId.isPresent()) {
				return byId.get();
			}
		}
		return categories.findByName(raw.getName())
				.orElseGet(() -> categories.save(raw));
	}

	private void importAuctions() throws Exception {
		List<Auction> list = readList("auctions.json", new TypeReference<>() {});
		for (Auction auction : list) {
			if (auction.getId() != null && auctions.findById(auction.getId()).isPresent()) {
				continue;
			}
			auctions.save(auction);
		}
	}

	private void importTransactions() throws Exception {
		List<BidTransaction> list = readList("transactions.json", new TypeReference<>() {});
		for (BidTransaction tx : list) {
			transactions.save(tx);
		}
	}

	private <T> List<T> readList(String name, TypeReference<List<T>> type) throws Exception {
		Path file = DATA.resolve(name);
		if (!Files.exists(file) || Files.size(file) == 0) {
			return List.of();
		}
		return mapper.readValue(file.toFile(), type);
	}

	private void archiveJsonFiles() throws Exception {
		Path archive = DATA.resolve("archive-json");
		Files.createDirectories(archive);
		for (String name : List.of(
				"users.json", "categories.json", "products.json",
				"auctions.json", "transactions.json", "bids.json")) {
			Path src = DATA.resolve(name);
			if (Files.exists(src)) {
				Files.move(src, archive.resolve(name));
			}
		}
	}

	private static String text(JsonNode node, String field) {
		JsonNode value = node.get(field);
		return value == null || value.isNull() ? null : value.asText();
	}
}
