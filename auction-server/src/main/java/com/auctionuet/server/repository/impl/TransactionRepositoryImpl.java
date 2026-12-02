package com.auctionuet.server.repository.impl;

import com.auctionuet.server.model.BidTransaction;
import com.auctionuet.server.repository.TransactionRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.stereotype.Repository;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

// Impl: đọc/ghi BidTransaction xuống auction-server/data/transactions.json
@Repository
public class TransactionRepositoryImpl implements TransactionRepository {
    private static final String FILE_PATH = "auction-server/data/transactions.json";
    private final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule()) // hỗ trợ LocalDateTime
            .enable(SerializationFeature.INDENT_OUTPUT); // JSON dễ đọc

    @Override
    public BidTransaction save(BidTransaction tx) { // thêm mới hoặc cập nhật theo id
        List<BidTransaction> list = readFromFile();
        if (tx.getId() == null || tx.getId().isEmpty()) {
            tx.setId(UUID.randomUUID().toString());
            list.add(tx);
        } else {
            list.removeIf(t -> t.getId() != null && t.getId().equals(tx.getId()));
            list.add(tx);
        }
        writeToFile(list);
        return tx;
    }

    @Override
    public List<BidTransaction> findByUserId(String userId) { // lọc theo user
        return readFromFile().stream()
                .filter(t -> t.getUserId() != null && t.getUserId().equals(userId))
                .collect(Collectors.toList());
    }

    @Override
    public List<BidTransaction> findByAuctionId(String auctionId) { // lọc theo phiên
        return readFromFile().stream()
                .filter(t -> t.getAuctionId() != null && t.getAuctionId().equals(auctionId))
                .collect(Collectors.toList());
    }

    @Override
    public List<BidTransaction> findAll() { // lấy hết
        return readFromFile();
    }

    private List<BidTransaction> readFromFile() { // đọc JSON → List
        File file = new File(FILE_PATH);
        if (!file.exists() || file.length() == 0) {
            return new ArrayList<>();
        }
        try {
            return mapper.readValue(file, new TypeReference<List<BidTransaction>>() {});
        } catch (IOException e) {
            throw new RuntimeException("Lỗi khi đọc file " + FILE_PATH, e);
        }
    }

    private void writeToFile(List<BidTransaction> list) { // ghi đè List → JSON
        File file = new File(FILE_PATH);
        if (file.getParentFile() != null && !file.getParentFile().exists()) {
            file.getParentFile().mkdirs();
        }
        try {
            mapper.writeValue(file, list);
        } catch (IOException e) {
            throw new RuntimeException("Lỗi khi ghi file " + FILE_PATH, e);
        }
    }
}
