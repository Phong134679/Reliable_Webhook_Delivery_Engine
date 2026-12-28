# Bài toán vận hành: Xử lý thông tin bằng AI và giao nhận thông báo đáng tin cậy

## 1. Bối cảnh công ty của tôi

Công ty tôi đang tăng trưởng và mỗi ngày phát sinh rất nhiều sự kiện quan trọng cần được xử lý và báo tin sang các bộ phận khác hoặc đối tác bên ngoài. Ví dụ:

* Một khách hàng vừa hoàn tất thanh toán đơn hàng.
* Một nhân viên hoặc khách hàng gửi lên chứng từ, hóa đơn, email khiếu nại hay báo cáo cần đọc hiểu nhanh để phân loại và lấy thông tin chính trước khi chuyển cho bộ phận kế toán, kho vận hoặc chăm sóc khách hàng.
* Một quy trình nội bộ vừa chạy xong và cần báo ngay cho hệ thống của đối tác để họ tiếp tục khâu giao hàng, xuất hóa đơn hoặc cập nhật trạng thái.

Trước đây, những việc này làm bán tự động hoặc gửi thẳng cho nhau. Lúc ít đơn thì còn xoay xở được bằng mắt thường và nhắn tin nhắc nhau. Nhưng gần đây, lượng giao dịch và giấy tờ tăng lên, kèm theo việc công ty bắt đầu muốn tận dụng AI để đỡ tốn người ngồi đọc tay, mọi thứ bắt đầu rối loạn.

## 2. Những vấn đề khiến tôi đau đầu nhất hiện nay

Tôi không rành kỹ thuật để chỉ định phải thiết kế đầu vào, đầu ra hay lưu trữ thế nào. Dưới góc nhìn người điều hành, đây là những chuyện thật đang xảy ra và làm công ty tôi mất tiền, mất uy tín:

1. **Thông tin bị thất lạc mà không ai biết:** Có những đơn đã thu tiền xong, nhưng phía đối tác khẳng định chưa bao giờ nhận được thông báo. Nhân viên hai bên phải ngồi dò lại từng giao dịch suốt nửa buổi mới phát hiện ra lúc đó bên đối tác đang bảo trì hoặc mạng chập chờn nên tin bị rơi mất luôn.
2. **Gửi lặp hoặc xử lý lặp ngoài ý muốn:** Có lúc khách bấm nút hai lần, hoặc hệ thống gửi đi rồi nhưng không nhận được câu trả lời rõ ràng nên không dám chắc bên kia đã nhận chưa. Gửi lại thì sợ đối tác ghi nhận thành hai đơn; không gửi lại thì sợ mất đơn.
3. **Đưa AI vào thì nhanh thật, nhưng không đáng tin để giao khoán:** Thử nghiệm cho AI tự đọc và phân loại giấy tờ thì có hôm rất tốt, nhưng có hôm nó trả về nội dung thiếu thông tin, sai định dạng, hoặc bị kẹt không trả lời. Tệ hơn là nếu cứ tự động cho nó thử đi thử lại không kiểm soát, chi phí AI cuối tháng tăng vọt mà kết quả vẫn sai.
4. **Một vài trường hợp lỗi làm nghẽn cả dây chuyền:** Chỉ cần vài hồ sơ sai thông tin hoặc một đối tác đang gặp trục trặc kéo dài là toàn bộ nhân sự và quy trình xử lý phía sau bị ùn ứ theo, trong khi hàng trăm giao dịch bình thường khác của khách hàng khác đáng lẽ phải đi qua ngay.
5. **Sự cố bất ngờ làm đứt gãy giữa chừng:** Đã từng có lần máy chạy bị khởi động lại, cúp điện hoặc cập nhật phần mềm đúng lúc đang xử lý dở hàng loạt hồ sơ. Khi bật lại thì không ai chắc cái nào đã xong, cái nào chưa gửi, cái nào cần làm lại.
6. **Chạy nhiều việc cùng lúc thì giẫm chân lên nhau:** Vào giờ cao điểm, công ty phải xử lý song song nhiều việc mới kịp tiến độ, nhưng lại phát sinh cảnh hai luồng cùng nhặt một hồ sơ rồi gửi cho đối tác hai lần.
7. **Không truy vết được khi khách hàng hoặc đối tác phàn nàn:** Khi đối tác gọi điện hỏi *"sao từ sáng tới giờ chưa thấy thông báo đơn X, hay sao dữ liệu AI tóm tắt đơn Y lại sai thế?"*, đội vận hành của tôi hiện không có chỗ nào để nhìn ngay một mạch từ lúc tiếp nhận, qua bước xử lý, đã thử bao nhiêu lần, dùng phiên bản hướng dẫn/AI nào, và kẹt vì lý do gì.

## 3. Những gì tôi mong muốn đạt được

Tôi cần bạn đề xuất và xây dựng một công cụ trung tâm đủ chắc chắn để tôi yên tâm giao cho đội vận hành dùng hàng ngày. Công cụ đó phải đảm bảo được những điều sau:

* **Đã nhận là không được làm mất:** Một khi công ty đã xác nhận tiếp nhận một sự kiện hoặc hồ sơ hợp lệ, dù sau đó mạng lỗi, đối tác sập, hay máy chủ khởi động lại giữa chừng, công việc đó vẫn phải được theo tới cùng.
* **Không tự tạo ra bản sao gây rắc rối:** Nếu đầu vào bị gửi trùng, công cụ phải đủ tỉnh táo để không nhân đôi công việc. Khi xử lý song song lúc cao điểm, cũng không được để một việc bị thực hiện đồng thời ở nhiều nơi.
* **Dùng AI có kỷ luật và kiểm soát chi phí:** AI chỉ được dùng đúng chỗ cần đọc hiểu/trích xuất. Kết quả AI trả về phải được kiểm tra chặt chẽ trước khi chuyển đi tiếp; nếu kết quả không dùng được hoặc AI đang quá tải thì phải có cách ứng xử hợp lý, biết điểm dừng để không đốt tiền vô ích.
* **Không để lỗi nhỏ làm tắc cả hệ thống:** Những việc sai dữ liệu từ gốc, địa chỉ nhận không tồn tại, hoặc đối tác hỏng quá lâu phải được tách riêng ra một chỗ gọn gàng để không chặn dòng công việc bình thường.
* **Mọi thứ đều minh bạch và cứu vãn được:** Đội vận hành luôn tra cứu được một hồ sơ cụ thể đang ở bước nào, từng thất bại mấy lần, vì sao hỏng, và có thể cho chạy lại dễ dàng sau khi sự cố phía đối tác được khắc phục (nhưng vẫn giữ nguyên lịch sử cũ để đối chiếu).
* **Từ chối rõ ràng những thứ không hợp lệ ngay từ cửa:** Hồ sơ thiếu điều kiện hoặc sai quy cách cần bị chặn và báo rõ lý do ngay lập tức thay vì cho lọt vào trong rồi mới phát sinh lỗi dây chuyền.
* **Dễ chạy, gọn nhẹ và không tốn kém hạ tầng:** Công ty tôi chưa lớn đến mức phải thuê nguyên đội vận hành hạ tầng đám mây phức tạp. Tôi muốn công cụ này **có thể mang đi chạy gọn gàng ở bất kỳ máy tính hoặc máy chủ đơn lẻ nào**, dễ bật lên để dùng thử, dễ kiểm tra khi chưa cần gắn dịch vụ trả phí bên ngoài.

## 4. Những thứ tôi chưa cần lúc này

Để tránh làm phức tạp quá mức và kéo dài thời gian, bạn không cần làm những việc sau:

* Không cần giao diện đẹp mắt hay cầu kỳ cho người dùng cuối; đội kỹ thuật và vận hành chỉ cần cách tra cứu và thao tác rõ ràng, nhanh gọn.
* Không cần xây hệ thống tài khoản, đăng nhập hay phân quyền phức tạp cho nhiều công ty khác nhau.
* Không cần thiết kế cho quy mô hàng triệu giao dịch mỗi phút trải trên hàng chục máy chủ. Tôi ưu tiên **tính đúng đắn, bền bỉ và dễ hiểu** trước.
* Không cần tự huấn luyện mô hình AI riêng; chỉ cần tận dụng AI như một công cụ hỗ trợ nhưng phải kiểm soát được rủi ro khi nó làm sai hoặc gián đoạn.

## 5. Cách tôi (người không rành kỹ thuật) đánh giá bạn làm tốt

Tôi sẽ không chấm điểm bằng cách đọc mã nguồn phức tạp, mà sẽ cùng đội của mình thử trực tiếp các tình huống sát với vận hành thật:

1. **Khi mọi thứ bình thường:** Gửi một loạt sự kiện và hồ sơ hợp lệ, tất cả đều được xử lý đầy đủ và chuyển tới nơi nhận nhanh chóng.
2. **Khi đối tác "lúc sống lúc chết":** Đối tác tạm thời ngừng phản hồi hoặc gặp trục trặc một lúc rồi mở lại — không sự kiện nào bị mất, và khi đối tác ổn định thì thông tin tự động tới nơi.
3. **Khi bên nhận từ chối hẳn hoặc hồ sơ sai từ đầu:** Hệ thống không cố chấp thử đi thử lại gây lãng phí, biết dừng lại đúng lúc và giữ lại lý do rõ ràng.
4. **Khi đối tác hỏng kéo dài:** Sự kiện vượt ngưỡng chờ được đưa vào danh sách chờ xử lý tay, không làm nghẽn việc của đối tác khác; sau khi đối tác sửa xong, nhân viên vận hành cho chạy lại là thành công.
5. **Khi có người gửi trùng hoặc giờ cao điểm:** Gửi lặp cùng một yêu cầu nhiều lần hay xử lý nhiều việc cùng lúc đều không gây nhân đôi sự kiện.
6. **Khi máy chạy bị tắt đột ngột giữa chừng:** Tắt ngang rồi bật lại đúng lúc còn nhiều việc đang dở dang — mọi việc chưa xong vẫn tiếp tục được hoàn tất đầy đủ.
7. **Khi AI trục trặc hoặc trả kết quả vô nghĩa:** Công cụ phát hiện ra kết quả không đạt chuẩn, không chuyển rác sang cho đối tác, không tự đốt chi phí thử lại vô hạn, và cho phép kiểm tra lại rõ ràng.
8. **Khi tôi hỏi lại một hồ sơ bất kỳ:** Bạn tra ra ngay trong vài giây: nó đã đi qua những bước nào, thất bại mấy lần, lý do gì, nếu có dùng AI thì tốn bao nhiêu và dùng phiên bản nào.
9. **Khi đưa cho một người khác chạy thử ở máy mới:** Họ có thể dựng lên và kiểm chứng lại các tình huống trên một cách gọn gàng mà không phải cấu hình rườm rà hay phụ thuộc vào tài khoản trả phí.

## 6. Ghi chú triển khai theo giai đoạn

Để giảm rủi ro, tôi mong muốn bạn giải quyết trọn vẹn theo hai bước rõ ràng trên cùng một nền tảng:

* **Bước 1:** Làm cho việc tiếp nhận và giao nhận thông báo giữa các hệ thống thật sự đáng tin cậy, không mất, không trùng, truy vết và khôi phục được.
* **Bước 2:** Bổ sung thêm khâu nhờ AI đọc hiểu/trích xuất thông tin trước khi giao nhận, đảm bảo vẫn giữ nguyên toàn bộ tính kỷ luật, khả năng chịu lỗi và kiểm soát chi phí như Bước 1.

Phần thiết kế chi tiết đầu vào ra sao, đầu ra thế nào, cấu trúc dữ liệu và phương án kỹ thuật tối ưu hoàn toàn do bạn chủ động đề xuất sao cho giải quyết dứt điểm những vấn đề trên.