/*  VAI TRÒ CỦA FILE:
- Dựa trên lớp cha Item, thiết kế lớp con Art với các đặc điểm của tác phẩm nghệ thuật
 */

package com.auctionuet.server.model;    // Xác định lớp Art thuộc package com.auctionuet.server.model
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Year;                  // Thư viện để xác định ngày giờ

@Entity
@Table(name = "art")
public class Art extends Item {
    private String artist;
    private int yearCreated;
    private String medium;

    protected Art() {
    }

    // Tương tự constructor trong Electronics.java
    @JsonCreator
    public Art (
            @JsonProperty("name") String name,
            @JsonProperty("description") String description,
            @JsonProperty("artist") String artist,
            @JsonProperty("yearCreated") int yearCreated,
            @JsonProperty("medium") String medium) {
        super(name, description);
        setArtist(artist);
        setYearCreated(yearCreated);
        setMedium(medium);
    }

    // Thiết kế lại phương thức trừu tượng của lớp cha
    @Override
    public String getItemType() {
        return "Art";
    }

    // Viết lại hàm Getter và Setter cho artist
    public String getArtist() {
        return artist;
    }
    public void setArtist(String artist) {
        if(artist == null || artist.isBlank()) {
            this.artist = "Unknown artist";
        }
        else {
            this.artist = artist.trim();
        }
    }

    // Viết lại hàm Getter và Setter cho yearCreated
    public int getYearCreated() {
        return yearCreated;
    }
    public void setYearCreated(int yearCreated) {
        // Nếu như năm tạo ra tác phẩm nhỏ hơn 0 hoặc lớn hơn năm hiện tại => Throw new exception
        if(yearCreated <= 0 || yearCreated > Year.now().getValue()) {
            throw new IllegalArgumentException("Invalid year");
        }
        this.yearCreated = yearCreated;
    }

    public String getMedium() {
        return medium;
    }
    public void setMedium(String medium) {
        if(medium == null || medium.isBlank()) {
            throw new IllegalArgumentException("Invalid medium");
        }
        else {
            this.medium = medium.trim();
        }
    }
}