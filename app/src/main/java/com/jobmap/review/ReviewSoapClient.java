
package com.jobmap.review;

import org.ksoap2.SoapEnvelope;
import org.ksoap2.serialization.SoapObject;
import org.ksoap2.serialization.SoapSerializationEnvelope;
import org.ksoap2.transport.HttpTransportSE;

public class ReviewSoapClient {

    // Thông tin kết nối SOAP do backend cung cấp
    private final String url;
    private final String namespace;
    private final String soapAction;

    // Tên phương thức gửi đánh giá
    private static final String METHOD_NAME = "createReview";

    // Thời gian chờ kết nối: 15 giây
    private static final int TIMEOUT = 15000;

    // Constructor nhận thông tin SOAP Server
    public ReviewSoapClient(String url,
                            String namespace,
                            String soapAction) {

        this.url = url;
        this.namespace = namespace;
        this.soapAction = soapAction;
    }

    // Gửi đánh giá lên SOAP Server
    public Object createReview(long applicationId,
                               int rating,
                               String comment) throws Exception {

        // Kiểm tra dữ liệu đầu vào
        if (applicationId <= 0) {
            throw new IllegalArgumentException(
                    "ID đơn ứng tuyển không hợp lệ");
        }

        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException(
                    "Điểm đánh giá phải từ 1 đến 5");
        }

        // Tạo yêu cầu SOAP
        SoapObject request = new SoapObject(
                namespace, METHOD_NAME);

        // Truyền các tham số cho phương thức createReview
        request.addProperty("applicationId", applicationId);
        request.addProperty("rating", rating);
        request.addProperty("comment", comment);

        // Tạo SOAP Envelope phiên bản 1.1
        SoapSerializationEnvelope envelope =
                new SoapSerializationEnvelope(
                        SoapEnvelope.VER11);

        // Đưa request vào Envelope
        envelope.setOutputSoapObject(request);

        // Tạo kết nối HTTP tới SOAP Server
        HttpTransportSE transport =
                new HttpTransportSE(url, TIMEOUT);

        // Gửi yêu cầu lên Server
        transport.call(soapAction, envelope);

        // Nhận kết quả trả về từ Server
        return envelope.getResponse();
    }
}
