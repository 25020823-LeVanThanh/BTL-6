package com.auctionuet.server.network.server;

import com.auctionuet.server.event.SocketBidListener;
import com.auctionuet.server.event.BidEventPublisher;
import com.auctionuet.server.manager.AuctionManager;
import com.auctionuet.server.model.Auction;
import com.auctionuet.server.repository.AuctionRepository;
import com.auctionuet.server.repository.BidRepository;
import com.auctionuet.server.repository.TransactionRepository;
import com.auctionuet.server.repository.UserRepository;
import com.auctionuet.server.repository.impl.AuctionRepositoryImpl;
import com.auctionuet.server.repository.impl.BidRepositoryImpl;
import com.auctionuet.server.repository.impl.TransactionRepositoryImpl;
import com.auctionuet.server.repository.impl.UserRepositoryImpl;
import com.auctionuet.server.service.AuctionService;
import com.auctionuet.server.service.AuthService;
import com.auctionuet.server.service.BidService;
import com.auctionuet.server.service.PermissionService;
import com.auctionuet.server.service.SessionService;
import com.auctionuet.server.service.TransactionService;
import com.auctionuet.server.service.UserService;
import com.auctionuet.server.service.WalletService;
import com.auctionuet.server.service.impl.AuctionServiceImpl;
import com.auctionuet.server.service.impl.AuthServiceImpl;
import com.auctionuet.server.service.impl.BidServiceImpl;
import com.auctionuet.server.service.impl.PermissionServiceImpl;
import com.auctionuet.server.service.impl.SessionServiceImpl;
import com.auctionuet.server.service.impl.TransactionServiceImpl;
import com.auctionuet.server.service.impl.UserServiceImpl;
import com.auctionuet.server.service.impl.WalletServiceImpl;
import com.auctionuet.server.repository.ProductRepository;
import com.auctionuet.server.repository.impl.ProductRepositoryImpl;
import com.auctionuet.server.repository.CategoryRepository;
import com.auctionuet.server.repository.impl.CategoryRepositoryImpl;
import com.auctionuet.server.network.handler.ItemHandler;

import com.auctionuet.server.service.CategoryService;
import com.auctionuet.server.service.ProductService;

import com.auctionuet.server.service.impl.CategoryServiceImpl;
import com.auctionuet.server.service.impl.ProductServiceImpl;


import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Ghép các service có sẵn vào router socket.
 * AuctionService và BidService tham chiếu vòng nên dùng LateAuctionService proxy.
 */
public final class SocketRuntime {
    private SocketRuntime() {}

    public static RequestRouter router(ConnectionHub hub) {
        UserRepository users = new UserRepositoryImpl();
        TransactionRepository txRepo = new TransactionRepositoryImpl();
        BidRepository bidRepo = new BidRepositoryImpl();
        AuctionRepository auctionRepository = new AuctionRepositoryImpl();

        SessionService sessions = new SessionServiceImpl(users);
        AuthService auth = new AuthServiceImpl(users, sessions);
        UserService userService = new UserServiceImpl(users);
        PermissionService permissions = new PermissionServiceImpl();

        TransactionService transactions = new TransactionServiceImpl(txRepo);
        WalletService wallet = new WalletServiceImpl(transactions, users);

        AuctionSubscriptionRegistry auctionSubscriptions = new AuctionSubscriptionRegistry();
        SocketBidListener socketBidListener = new SocketBidListener(auctionSubscriptions,userService);
        BidEventPublisher publisher = new BidEventPublisher(List.of(socketBidListener));

        LateAuctionService lateAuction = new LateAuctionService();
        BidService bids = new BidServiceImpl(wallet, lateAuction, publisher, bidRepo);
        AuctionService auctions = new AuctionServiceImpl(bids, wallet, publisher, auctionRepository, bidRepo);
        lateAuction.delegate = auctions;

        BidSubscribeSupport bidSubscribe = new BidSubscribeSupport(auctionSubscriptions);
        ProductRepository products = new ProductRepositoryImpl();
        CategoryRepository categories = new CategoryRepositoryImpl();
        CategoryService categoryService = new CategoryServiceImpl(categories, products);
        ProductService productService = new ProductServiceImpl(products, auctionRepository);
        categoryService.initializeDefaultCategories();

        // Khởi tạo Handler xử lý các yêu cầu về vật phẩm
        ItemHandler itemHandler = new ItemHandler(
                sessions,
                permissions,
                categoryService,
                productService,
                auctions
        );

        hub.setAuctionSubscriptions(auctionSubscriptions);
        loadAuctions(auctionRepository);


        return new RequestRouter(
                hub,
                auth,
                sessions,
                userService,
                permissions,
                transactions,
                auctions,
                auctionRepository,
                products,
                bids,
                bidSubscribe,
                wallet,
                itemHandler);

    }

    private static void loadAuctions(AuctionRepository auctionRepository) {
        for (Auction auction : auctionRepository.findAll()) {
            if (auction.getId() != null) {
                AuctionManager.getInstance().getStore().putIfAbsent(auction.getId(), auction);
            }
        }
    }

    private static final class LateAuctionService implements AuctionService {
        private AuctionService delegate;

        @Override
        public Auction create(Auction auction) {
            return delegate.create(auction);
        }

        @Override
        public void start(Auction auction) {
            delegate.start(auction);
        }

        @Override
        public void finish(Auction auction) {
            delegate.finish(auction);
        }

        @Override
        public void cancel(Auction auction) {
            delegate.cancel(auction);
        }

        @Override
        public void cancel(Auction auction, String reason) {
            delegate.cancel(auction, reason);
        }
        @Override
        public void cancel(Auction auction, String reason, String canceledByUserId) {
            delegate.cancel(auction, reason, canceledByUserId);
        }
        @Override
        public Optional<Auction> findById(String auctionId) {
            return delegate.findById(auctionId);
        }

        @Override
        public List<Auction> listAll() {
            return delegate.listAll();
        }

        @Override
        public Optional<com.auctionuet.server.model.LiveAuction> getLive(String auctionId) {
            return delegate.getLive(auctionId);
        }

        @Override
        public void updateEndTime(String auctionId, LocalDateTime newEndTime) {
            delegate.updateEndTime(auctionId, newEndTime);
        }
    }
}