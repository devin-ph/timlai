# TìmLại

Tìm lại ảnh trong thư viện ảnh trên điện thoại bằng câu hỏi tiếng Việt tự nhiên, mọi xử lý chạy trên máy của người dùng.

## Language

### Kho ảnh

**Ảnh** (photo):
Một file ảnh trên máy người dùng thuộc phạm vi của app: ảnh chụp màn hình, ảnh lưu về từ ứng dụng, hoặc ảnh chụp bằng máy ảnh có nhiều chữ. Là đơn vị được đánh chỉ mục và được trả về khi tìm; ảnh máy ảnh không có chữ không phải là Ảnh.
_Avoid_: ảnh chụp màn hình (khi đang nói về mọi Ảnh), item, tấm, file

**Nguồn** (source):
Nơi Ảnh xuất phát: máy ảnh, chụp màn hình (kèm ứng dụng đang mở lúc chụp), hoặc lưu về từ một ứng dụng như Zalo. Mỗi Ảnh có một Nguồn, có thể là không xác định; Nguồn không phải là Nhãn.
_Avoid_: ứng dụng nguồn, app nguồn

**Cụm gần trùng** (near-duplicate group):
Những Ảnh gần như giống hệt nhau, như các tấm chụp liên tiếp cùng một cảnh hoặc chụp màn hình cùng một nội dung nhiều lần. Một Cụm gần trùng được hiện ra như một kết quả.
_Avoid_: ảnh trùng, burst

### Hiểu ảnh

**Nhãn** (label):
Một loại nội dung trong một danh sách đóng (tin nhắn, lịch, vé, tài liệu, meme…) được gắn cho Ảnh. Một Ảnh có thể không có Nhãn nào hoặc có nhiều Nhãn.
_Avoid_: loại ảnh (vì gợi ý mỗi ảnh chỉ một loại), tag, category

**Thực thể** (entity):
Một mẩu thông tin có kiểu rõ ràng nhận ra được trong chữ của Ảnh: ngày giờ, số tiền, số điện thoại, đường link hoặc email.
_Avoid_: trường, field

**Mô tả** (caption):
Một câu tiếng Việt ngắn do model viết về nội dung một Ảnh, dùng để tìm Ảnh đó. Người dùng không thấy Mô tả; không phải Ảnh nào cũng có.
_Avoid_: caption, tiêu đề, tóm tắt

**Câu hỏi dự đoán** (predicted query):
Câu mà model đoán người dùng sẽ gõ để tìm một Ảnh, được lưu cùng Ảnh để giúp tìm nó. Người dùng không thấy.
_Avoid_: doc2query, câu hỏi dựng (từ đó dành cho bộ đo)

### Thời gian

**Thời điểm chụp** (capture time):
Lúc Ảnh xuất hiện trên máy người dùng: lúc bấm chụp, chụp màn hình hoặc lưu về. Mỗi Ảnh có đúng một Thời điểm chụp.
_Avoid_: ngày chụp, ngày tạo, ngày lưu

**Thời điểm nội dung** (content time):
Các ngày giờ được ghi bên trong Ảnh, như ngày giao dịch trên biên lai hay ngày thi trên lịch thi. Một Ảnh có thể không có, có một hoặc có nhiều Thời điểm nội dung, nằm trước hoặc sau Thời điểm chụp.
_Avoid_: ngày trong ảnh, ngày ghi trên ảnh

**Cụm thời gian** (time expression):
Phần của Câu hỏi tìm lại nói về thời gian, như "tuần trước", "Tết năm ngoái" hay "20/11".
_Avoid_: mốc thời gian, biểu thức thời gian

**Lúc hỏi** (query time):
Lúc Câu hỏi tìm lại được gõ. Cụm thời gian tương đối như "hôm qua" được hiểu theo Lúc hỏi.
_Avoid_: thời điểm hỏi (chữ "Thời điểm" dành cho Thời điểm chụp và Thời điểm nội dung), now

### Câu hỏi

**Câu hỏi tìm lại** (known-item query):
Câu người dùng gõ để tìm lại một Ảnh cụ thể mà họ biết chắc là có trong máy.
_Avoid_: truy vấn, query, câu tìm kiếm

**Câu hỏi tìm tập** (set query):
Câu mà đáp án là cả một nhóm Ảnh, như "ảnh hôm đi chơi 20/11" hay "ảnh biển".
_Avoid_: câu hỏi khám phá

**Lần tìm** (search session):
Một lượt tìm từ lúc người dùng chạm vào ô tìm tới lúc rời màn tìm hoặc xóa trắng ô. Trong một Lần tìm, người dùng có thể gõ lại câu hỏi nhiều lần.
_Avoid_: phiên tìm, session, lượt truy vấn

### Đánh giá

**Đáp án** (target):
Ảnh duy nhất mà một Câu hỏi tìm lại nhắm tới. Kết quả được tính là trúng khi nó là Đáp án hoặc là một Cụm gần trùng chứa Đáp án.
_Avoid_: ground truth, ảnh đúng

**Câu hỏi thật** (real query):
Câu hỏi tìm lại được viết ra lúc người dùng thật sự cần tìm một Ảnh, trước khi biết Ảnh đó nằm đâu.
_Avoid_: câu hỏi tự nhiên

**Câu hỏi dựng** (constructed query):
Câu hỏi tìm lại được viết ra khi đã nhìn thấy Đáp án, do người hoặc do model viết.
_Avoid_: câu hỏi tổng hợp (từ này dành cho câu hỏi cộng, đếm), synthetic query

**Ảnh nhiễu** (distractor):
Ảnh không thuộc kho của người dùng, được thêm vào khi đo để việc tìm khó như trên một kho lớn. Ảnh nhiễu được đánh chỉ mục như Ảnh nhưng không bao giờ là Đáp án.
_Avoid_: ảnh giả, ảnh độn, distractor
