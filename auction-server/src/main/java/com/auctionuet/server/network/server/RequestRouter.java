// Điều phối theo ActionType: chọn handler/nghiệp vụ và trả Response.
package com.auctionuet.server.network.server;

import com.auctionuet.protocol.ActionType;//Enum tên lệnh (PING, LOGIN, PLACE_BID, …) — router switch theo cái này
import com.auctionuet.protocol.Request;//Gói tin client gửi lên: action + data + token
import com.auctionuet.protocol.Response;//Gói tin server trả lời request: type=RESPONSE, status OK/ERROR, message/data
import org.springframework.stereotype.Component;

@Component
public class RequestRouter {
    public Response route(Request req, ClientHandler client){
        if(req==null||req.getAction()==null){
            return Response.error("Request không hợp lệ");
        }
        try{
            return switch (req.getAction()){
                case PING->Response.ok("PONG");
                //TODO sau:LOGIN, CREATE_AUCTION, PLACE_BID, ...
                default -> Response.error("Chưa hỗ trợ: " + req.getAction());
            };
        }catch (Exception e){
            return Response.error(e.getMessage() != null ? e.getMessage() : "Lỗi server");
        }
    }
}
