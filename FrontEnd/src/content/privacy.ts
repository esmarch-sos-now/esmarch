// Chính sách bảo mật (/chinh-sach-bao-mat): trang công khai cho website và ứng dụng SOS NOW (Android, Wear OS, iOS).
// Nội dung bám theo code: FrontEnd, BackEnd (app/modules/support, app/voice, app/core) và Mobile (vn.esmarch.app).
// Each section body is a list of blocks: a string is a paragraph, an array is a bullet list.

export const PRIVACY_PATH = '/chinh-sach-bao-mat'

// TODO: replace with the team's real contact email before publishing
export const PRIVACY_CONTACT_EMAIL = 'lienhe@sosnow.vn'

/** Effective date of this version (ISO, shown as dd/mm/yyyy). */
export const PRIVACY_EFFECTIVE_DATE = '2026-12-08'

/** A list item, optionally led by a bold term ("Vị trí: ..."). */
export type PrivacyItem = string | { term: string; text: string }
export type PrivacyBlock = string | PrivacyItem[]
export type PrivacySection = { id: string; title: string; body: PrivacyBlock[] }

export const privacyCopy = {
  title: 'Chính sách bảo mật',
  lede:
    'Chính sách này giải thích SOS NOW thu thập thông tin gì, dùng để làm gì, chia sẻ với ai và bạn có những quyền gì, khi bạn dùng trang web SOS NOW và ứng dụng SOS NOW trên Android, Wear OS và iOS.',
  effective: 'Có hiệu lực từ',
  tocTitle: 'Nội dung',
  summaryTitle: 'Tóm tắt',
  summary: [
    'Các tính năng khẩn cấp (nút SOS, hướng dẫn sơ cứu, tìm cơ sở y tế) dùng được mà không cần tài khoản.',
    'Vị trí chỉ được lấy khi bạn dùng tính năng cần đến nó. Vị trí, số điện thoại, mô tả và ảnh trong yêu cầu tìm người hỗ trợ bị xoá khi yêu cầu kết thúc.',
    'Ứng dụng di động không ghi âm và không lưu âm thanh. Camera của bài luyện nhận biết đột quỵ được xử lý ngay trong trình duyệt, không gửi đi.',
    'Ứng dụng chỉ mở trình gọi điện của máy; chúng tôi không thực hiện, không ghi âm và không biết nội dung cuộc gọi.',
    'Chúng tôi không bán dữ liệu, không hiển thị quảng cáo và không dùng công cụ theo dõi quảng cáo.'
  ],
  contactLead: 'Câu hỏi hoặc yêu cầu về dữ liệu cá nhân, hãy gửi email tới',
  emergency: 'Trong nguy hiểm tính mạng, hãy gọi ngay',
  backHome: 'Về trang chủ'
}

export const privacySections: PrivacySection[] = [
  {
    id: 'pham-vi',
    title: '1. Chúng tôi là ai và chính sách áp dụng cho đâu',
    body: [
      'SOS NOW do nhóm ESMARCH phát triển (gọi chung là "chúng tôi"). Chính sách này áp dụng cho:',
      [
        { term: 'Trang web SOS NOW', text: 'gồm trang giới thiệu, các màn hình sơ cứu, trợ lý giọng nói, luyện tập, tìm người hỗ trợ và tài khoản.' },
        { term: 'Ứng dụng SOS NOW', text: 'trên điện thoại Android, đồng hồ Wear OS và iPhone (mã ứng dụng vn.esmarch.app).' },
        { term: 'Máy chủ SOS NOW', text: 'nơi xử lý yêu cầu tìm người hỗ trợ, tài khoản, khóa học và trợ lý giọng nói.' }
      ],
      'Khi dùng SOS NOW, bạn đồng ý với cách xử lý dữ liệu được mô tả ở đây. Với những dữ liệu nhạy cảm như vị trí, số điện thoại, ảnh hiện trường hay giọng nói, chúng tôi luôn hỏi bạn trước (hộp đồng ý trên màn hình hoặc hộp xin quyền của hệ điều hành, trình duyệt).'
    ]
  },
  {
    id: 'luu-y-y-te',
    title: '2. Lưu ý quan trọng về y tế',
    body: [
      'SOS NOW cung cấp hướng dẫn sơ cứu để bạn tham khảo trong lúc chờ lực lượng cấp cứu. Ứng dụng không chẩn đoán bệnh, không thay thế tổng đài cấp cứu 115 và không thay thế bác sĩ hay nhân viên y tế. Trong nguy hiểm tính mạng, hãy gọi 115 trước tiên và làm theo hướng dẫn của tổng đài viên.',
      'Người hỗ trợ trên SOS NOW là tình nguyện viên đã học khóa sơ cứu của chúng tôi, không phải nhân viên y tế, và chúng tôi không bảo đảm sẽ luôn có người hỗ trợ ở gần.'
    ]
  },
  {
    id: 'vi-tri',
    title: '3. Vị trí',
    body: [
      'Chúng tôi chỉ hỏi quyền vị trí khi bạn dùng tính năng cần đến nó, và chỉ lấy vị trí khi bạn đang ở màn hình đó. Ứng dụng không theo dõi vị trí khi chạy nền.',
      [
        { term: 'Tìm cơ sở y tế gần nhất', text: 'vị trí được làm tròn (khoảng 11 m) rồi gửi tới máy chủ để tính các cơ sở gần bạn; máy chủ không lưu vị trí này. Khi chưa kết nối máy chủ, ứng dụng di động tự tính khoảng cách ngay trên máy từ danh sách cơ sở có sẵn.' },
        { term: 'Chỉ đường trên trang web', text: 'khi bạn bấm "Dẫn đường", vị trí của bạn và vị trí cơ sở y tế được gửi tới Mapbox để tìm tuyến đường. Trên ứng dụng di động, nút chỉ đường mở ứng dụng hoặc trang Google Maps với điểm đến là cơ sở y tế.' },
        { term: 'Gửi yêu cầu tìm người hỗ trợ', text: 'vị trí chính xác được gắn vào yêu cầu (xem mục 4).' },
        { term: 'Chế độ "Sẵn sàng hỗ trợ"', text: 'nếu bạn là người hỗ trợ và cho phép vị trí, vị trí được dùng để báo cho bạn những người cần giúp ở gần trước. Vị trí chỉ được lưu khi bạn đang sẵn sàng hoặc đang hỗ trợ, và bị xoá khi bạn tắt hoặc khi yêu cầu kết thúc.' }
      ],
      'Bạn có thể từ chối hoặc thu hồi quyền vị trí bất cứ lúc nào trong cài đặt của máy hoặc trình duyệt. Khi đó các tính năng khác vẫn dùng được, chỉ những phần cần vị trí sẽ không hoạt động hoặc hiển thị kết quả mặc định.'
    ]
  },
  {
    id: 'yeu-cau-ho-tro',
    title: '4. Yêu cầu tìm người hỗ trợ',
    body: [
      'Khi bạn gửi tín hiệu tìm người hỗ trợ, sau khi đánh dấu đồng ý, những thông tin sau được gửi tới máy chủ SOS NOW:',
      [
        'Vị trí (vĩ độ, kinh độ) và khu vực gần đúng của bạn.',
        'Số điện thoại để người hỗ trợ gọi lại.',
        'Mô tả ngắn về tình huống (tối đa 500 ký tự).',
        'Tối đa 3 ảnh hiện trường bạn tự chọn; trên trang web có thể thêm 1 video ngắn. Ứng dụng di động chỉ gửi ảnh bạn chọn qua trình chọn ảnh của hệ thống (đã thu nhỏ), không tự truy cập thư viện ảnh hay camera.'
      ],
      'Ai thấy thông tin nào:',
      [
        { term: 'Người hỗ trợ được báo', text: '(những người hỗ trợ đã được xác minh, đang sẵn sàng, ở gần bạn) thấy tình huống, mô tả ngắn, khu vực gần đúng, khoảng cách làm tròn tới 100 m, cùng ảnh và video hiện trường.' },
        { term: 'Người nhận trợ giúp', text: '(chỉ một người) mới thấy vị trí chính xác và số điện thoại của bạn để tìm đến và gọi lại.' },
        { term: 'Bạn', text: 'thấy tên hiển thị, số điện thoại, vị trí đang di chuyển và các khóa học đã hoàn thành của người nhận trợ giúp, để bạn biết ai đang đến.' }
      ],
      'Vị trí, số điện thoại, mô tả, ảnh và video bị xoá khỏi máy chủ khi yêu cầu kết thúc: khi người hỗ trợ đánh dấu hoàn thành, khi bạn huỷ, hoặc khi yêu cầu hết hạn. Ảnh và video được lưu trong kho lưu trữ riêng tư trong thời gian đó và chỉ người được phép mới xem được. Phần còn lại của yêu cầu (trạng thái, thời gian) không chứa thông tin liên hệ hay vị trí.',
      'Người hỗ trợ cam kết giữ kín thông tin của người cần giúp. Tuy vậy, khi đã chia sẻ số điện thoại với người nhận trợ giúp, việc họ gọi lại cho bạn nằm ngoài hệ thống của chúng tôi.'
    ]
  },
  {
    id: 'giong-noi',
    title: '5. Micro và giọng nói',
    body: [
      'Micro chỉ được dùng khi bạn bấm nút nói, bật lệnh giọng nói hoặc gọi trợ lý, và luôn cần bạn cho phép trước.',
      [
        { term: 'Ứng dụng di động', text: 'lời nói được chuyển thành chữ bằng dịch vụ nhận dạng giọng nói của hệ điều hành (SpeechRecognizer trên Android, khung Speech của Apple trên iOS). Tùy cài đặt của máy, dịch vụ này có thể xử lý âm thanh trên thiết bị hoặc trên máy chủ của Google hay Apple theo chính sách của họ. Ứng dụng SOS NOW chỉ nhận lại phần chữ để tìm hướng dẫn phù hợp hoặc nhận lệnh "tiếp", "nhắc lại", "gọi 115" ngay trên máy; ứng dụng không ghi âm, không lưu và không gửi âm thanh tới máy chủ của chúng tôi.' },
        { term: 'Lệnh giọng nói trên trang web', text: '(màn hướng dẫn từng bước, bài luyện nhận biết đột quỵ) dùng tính năng nhận dạng giọng nói có sẵn của trình duyệt. Một số trình duyệt, ví dụ Chrome, gửi âm thanh tới máy chủ của nhà cung cấp trình duyệt để nhận dạng. Trang web không lưu âm thanh.' },
        { term: 'Trợ lý sơ cứu bằng giọng nói trên trang web', text: 'âm thanh từ micro được truyền trực tiếp từ trình duyệt tới dịch vụ AI của OpenAI để trợ lý nghe và trả lời. Máy chủ của chúng tôi chỉ mở cuộc gọi và giữ tạm những gì cần cho cuộc gọi (ví dụ tình trạng người bị nạn bạn đã kể, hướng dẫn đang mở); phần này bị xoá khi cuộc gọi kết thúc. Chúng tôi không lưu bản ghi âm. Mỗi cuộc gọi có thời gian tối đa.' },
        { term: 'Ghi âm mô tả trong yêu cầu hỗ trợ (trang web)', text: 'đoạn ghi âm ngắn (tối đa 60 giây) được gửi qua máy chủ của chúng tôi tới dịch vụ chuyển giọng nói thành chữ của OpenAI để điền vào ô mô tả, rồi bị bỏ đi; chúng tôi không lưu đoạn ghi âm.' }
      ]
    ]
  },
  {
    id: 'camera',
    title: '6. Camera',
    body: [
      'Bài luyện nhận biết dấu hiệu đột quỵ trên trang web dùng camera để nhận diện khuôn mặt và tư thế tay bằng thư viện MediaPipe chạy ngay trong trình duyệt. Hình ảnh từ camera được xử lý trên máy của bạn, không được gửi lên máy chủ và không được lưu. Trình duyệt chỉ tải về thư viện và mô hình nhận diện (từ jsDelivr và Google), không gửi hình ảnh đi.',
      'Ứng dụng di động không xin quyền camera.'
    ]
  },
  {
    id: 'tai-khoan',
    title: '7. Tài khoản và khóa học',
    body: [
      'Bạn không cần tài khoản để dùng các tính năng khẩn cấp. Tài khoản hiện được tạo và quản lý trên trang web; ứng dụng di động chưa có đăng nhập.',
      [
        { term: 'Khi đăng ký', text: 'chúng tôi lưu số điện thoại di động (được xác minh bằng mã gửi qua SMS), mật khẩu (chỉ lưu ở dạng đã mã hoá một chiều, chúng tôi không đọc được) và tên hiển thị nếu bạn nhập. Tài khoản được quản lý bằng dịch vụ xác thực Supabase.' },
        { term: 'Khi dùng tài khoản', text: 'máy chủ lưu mã tài khoản, số điện thoại, tên hiển thị, vai trò, thời gian tạo và trạng thái khoá tài khoản; trình duyệt lưu cookie phiên đăng nhập.' },
        { term: 'Khóa học sơ cứu', text: 'nếu bạn học khi đã đăng nhập, chúng tôi lưu tiến độ xem bài, kết quả bài kiểm tra và thời điểm hoàn thành, để hiển thị các khóa bạn đã học xong và xét điều kiện đăng ký người hỗ trợ.' }
      ]
    ]
  },
  {
    id: 'nguoi-ho-tro',
    title: '8. Người hỗ trợ',
    body: [
      'Nếu bạn đăng ký làm người hỗ trợ, ngoài thông tin tài khoản chúng tôi lưu: tên hiển thị, số điện thoại đã xác minh (để người cần giúp gọi lại), email bạn cung cấp để nhận kết quả xét duyệt, danh sách khóa học đã hoàn thành và cam kết của bạn. Quản trị viên của SOS NOW xem các thông tin này để xác minh hồ sơ. Email chỉ dùng để gửi kết quả xét duyệt.',
      'Khi bạn nhận một yêu cầu, người cần giúp sẽ thấy tên hiển thị, số điện thoại, vị trí đang di chuyển của bạn và các khóa học bạn đã hoàn thành. Vị trí của bạn bị xoá khi yêu cầu kết thúc hoặc khi bạn tắt chế độ sẵn sàng.'
    ]
  },
  {
    id: 'tren-thiet-bi',
    title: '9. Dữ liệu lưu trên thiết bị của bạn',
    body: [
      'Một số thông tin chỉ nằm trên máy của bạn để ứng dụng hoạt động, không được gửi cho chúng tôi:',
      [
        { term: 'Ứng dụng di động', text: 'cài đặt (chữ lớn, chế độ êm, đã xem giới thiệu, địa chỉ máy chủ), nhật ký ngày luyện tập, điểm cao nhất của bài kiểm tra, phiên hướng dẫn đang mở (tình huống, bước, thời gian) và mã của yêu cầu hỗ trợ đang diễn ra để bạn theo dõi tiếp. Ứng dụng tắt tính năng sao lưu tự động, nên dữ liệu này không được sao lưu lên đám mây.' },
        { term: 'Đồng hồ Wear OS', text: 'phiên hướng dẫn đang mở được đồng bộ giữa điện thoại và đồng hồ đã ghép đôi qua dịch vụ Wear OS của Google Play, để bạn xem tiếp bước sơ cứu trên đồng hồ. Khi bạn bấm SOS trên đồng hồ, đồng hồ chỉ gửi một mã yêu cầu sang điện thoại, không gửi vị trí.' },
        { term: 'Trang web', text: 'nhật ký ngày luyện tập (bộ nhớ cục bộ của trình duyệt), yêu cầu hỗ trợ đang diễn ra (bộ nhớ phiên, mất khi đóng thẻ) và cookie phiên đăng nhập. Trang web không dùng cookie quảng cáo hay cookie theo dõi.' }
      ],
      'Bạn có thể xoá dữ liệu này bằng cách xoá dữ liệu ứng dụng, gỡ ứng dụng hoặc xoá dữ liệu trang web trong trình duyệt.'
    ]
  },
  {
    id: 'thong-bao-cuoc-goi',
    title: '10. Thông báo và cuộc gọi',
    body: [
      [
        { term: 'Thông báo', text: 'ứng dụng Android xin quyền thông báo để báo trên điện thoại khi bạn bấm SOS trên đồng hồ. Chúng tôi không gửi thông báo quảng cáo.' },
        { term: 'Cuộc gọi', text: 'khi bạn bấm gọi 115, gọi cơ sở y tế hoặc gọi người hỗ trợ, ứng dụng và trang web chỉ mở trình gọi điện của máy với số đã điền sẵn để bạn tự bấm gọi. Chúng tôi không tự thực hiện cuộc gọi, không ghi âm và không biết nội dung hay thời lượng cuộc gọi.' }
      ]
    ]
  },
  {
    id: 'bao-cao-su-co',
    title: '11. Báo cáo sự cố ứng dụng',
    body: [
      'Ứng dụng di động dùng Firebase Crashlytics của Google để gửi báo cáo khi ứng dụng gặp lỗi hoặc bị thoát đột ngột, giúp chúng tôi sửa lỗi. Báo cáo gồm: thông tin kỹ thuật về lỗi (vị trí lỗi trong mã nguồn), thời điểm xảy ra, dòng máy, phiên bản hệ điều hành, phiên bản ứng dụng và một mã cài đặt ngẫu nhiên do Firebase tạo. Báo cáo không chứa vị trí, số điện thoại, ảnh, âm thanh hay nội dung bạn nhập.'
    ]
  },
  {
    id: 'ben-thu-ba',
    title: '12. Đối tác xử lý dữ liệu',
    body: [
      'Chúng tôi không bán dữ liệu cá nhân và không chia sẻ dữ liệu cho mục đích quảng cáo. Để vận hành dịch vụ, chúng tôi dùng các nhà cung cấp sau; mỗi bên chỉ nhận phần dữ liệu cần cho việc của mình:',
      [
        { term: 'Supabase', text: 'xác thực tài khoản (số điện thoại, mật khẩu đã mã hoá, tên hiển thị) và gửi mã SMS qua nhà cung cấp SMS của họ; kho lưu trữ riêng tư cho ảnh, video hiện trường; tín hiệu cập nhật thời gian thực (không chứa dữ liệu cá nhân).' },
        { term: 'Vercel', text: 'lưu trữ trang web và máy chủ SOS NOW; như mọi máy chủ web, có thể ghi nhật ký kỹ thuật như địa chỉ IP và thời gian truy cập.' },
        { term: 'OpenAI', text: 'trợ lý sơ cứu bằng giọng nói và chuyển giọng nói thành chữ trên trang web.' },
        { term: 'Mapbox', text: 'bản đồ và chỉ đường trên trang web (nhận vị trí của bạn khi bạn yêu cầu chỉ đường).' },
        { term: 'Resend', text: 'gửi email kết quả xét duyệt người hỗ trợ.' },
        { term: 'Google', text: 'nhận dạng giọng nói của Android và Chrome, đồng bộ đồng hồ Wear OS, Google Maps khi bạn mở chỉ đường từ ứng dụng, Firebase Crashlytics, và tải mô hình nhận diện cho bài luyện tập.' },
        { term: 'Apple', text: 'nhận dạng giọng nói trên iOS.' }
      ],
      'Một số nhà cung cấp có thể xử lý dữ liệu ở máy chủ đặt ngoài Việt Nam. Chúng tôi chỉ dùng các nhà cung cấp có biện pháp bảo mật phù hợp và xử lý dữ liệu theo quy định của pháp luật Việt Nam về bảo vệ dữ liệu cá nhân.',
      'Ứng dụng di động cho phép nhập địa chỉ máy chủ khác trong phần cài đặt. Nếu bạn dùng một máy chủ không phải của SOS NOW, yêu cầu hỗ trợ (gồm vị trí và số điện thoại) sẽ được gửi tới máy chủ đó và không thuộc phạm vi chính sách này.'
    ]
  },
  {
    id: 'luu-giu',
    title: '13. Thời gian lưu giữ',
    body: [
      [
        { term: 'Yêu cầu tìm người hỗ trợ', text: 'vị trí, số điện thoại, mô tả, ảnh và video bị xoá khi yêu cầu kết thúc (hoàn thành, huỷ hoặc hết hạn).' },
        { term: 'Vị trí người hỗ trợ', text: 'chỉ giữ khi đang sẵn sàng hoặc đang hỗ trợ; tự hết hạn sau vài phút nếu không được cập nhật.' },
        { term: 'Cuộc gọi trợ lý giọng nói', text: 'nội dung tạm của cuộc gọi bị xoá khi cuộc gọi kết thúc; một bản ghi kỹ thuật không chứa nội dung (gồm địa chỉ IP đã được băm) được giữ thêm một thời gian ngắn để giới hạn số cuộc gọi, rồi bị xoá.' },
        { term: 'Tài khoản, tiến độ khóa học và hồ sơ người hỗ trợ', text: 'giữ cho tới khi bạn yêu cầu xoá.' },
        { term: 'Báo cáo sự cố', text: 'giữ theo thời hạn mặc định của Firebase Crashlytics.' }
      ]
    ]
  },
  {
    id: 'quyen-cua-ban',
    title: '14. Quyền của bạn',
    body: [
      [
        { term: 'Xem và sửa', text: 'bạn xem và sửa tên hiển thị, đổi mật khẩu, đăng xuất khỏi mọi thiết bị trong trang Tài khoản. Bạn có thể yêu cầu chúng tôi cung cấp bản sao dữ liệu chúng tôi đang giữ về bạn.' },
        { term: 'Xoá', text: 'bạn có thể yêu cầu xoá tài khoản cùng tiến độ khóa học và hồ sơ người hỗ trợ bằng cách gửi email từ hoặc kèm số điện thoại của tài khoản. Chúng tôi sẽ xác minh rồi xoá dữ liệu, trừ phần pháp luật buộc phải giữ.' },
        { term: 'Rút lại sự đồng ý', text: 'bạn có thể thu hồi quyền vị trí, micro, camera, thông báo trong cài đặt của máy hoặc trình duyệt; huỷ yêu cầu hỗ trợ đang diễn ra; tắt chế độ sẵn sàng hỗ trợ. Việc rút lại không ảnh hưởng tới dữ liệu đã xử lý trước đó.' },
        { term: 'Khiếu nại', text: 'nếu bạn cho rằng dữ liệu của mình bị xử lý sai, hãy liên hệ chúng tôi trước; bạn cũng có quyền khiếu nại tới cơ quan nhà nước có thẩm quyền.' }
      ]
    ]
  },
  {
    id: 'bao-mat',
    title: '15. Bảo mật',
    body: [
      'Mọi kết nối giữa ứng dụng, trang web và máy chủ đều được mã hoá bằng HTTPS; ứng dụng di động từ chối kết nối không mã hoá. Mật khẩu chỉ được lưu ở dạng đã mã hoá một chiều. Ảnh, video hiện trường nằm trong kho lưu trữ riêng tư và chỉ người được phép xem. Mỗi yêu cầu hỗ trợ có mã truy cập riêng: chỉ thiết bị đã gửi yêu cầu mới theo dõi hoặc huỷ được.',
      'Không có hệ thống nào an toàn tuyệt đối. Nếu xảy ra sự cố lộ dữ liệu ảnh hưởng tới bạn, chúng tôi sẽ thông báo và xử lý theo quy định của pháp luật.'
    ]
  },
  {
    id: 'tre-em',
    title: '16. Trẻ em',
    body: [
      'SOS NOW dành cho người dùng phổ thông, phục vụ các tình huống khẩn cấp, và không hướng tới trẻ em dưới 13 tuổi. Ai cũng có thể dùng nút SOS và hướng dẫn sơ cứu khi cần. Người dưới 16 tuổi chỉ nên tạo tài khoản hoặc đăng ký làm người hỗ trợ khi có sự đồng ý của cha mẹ hoặc người giám hộ. Nếu biết mình đã thu thập dữ liệu của trẻ em mà không có sự đồng ý phù hợp, chúng tôi sẽ xoá dữ liệu đó.'
    ]
  },
  {
    id: 'thay-doi',
    title: '17. Thay đổi chính sách',
    body: [
      'Chúng tôi có thể cập nhật chính sách này khi SOS NOW thay đổi. Bản mới luôn được đăng tại trang này cùng ngày có hiệu lực. Nếu thay đổi quan trọng ảnh hưởng tới cách dùng dữ liệu của bạn, chúng tôi sẽ thông báo trên trang web hoặc trong ứng dụng.'
    ]
  },
  {
    id: 'lien-he',
    title: '18. Liên hệ',
    body: [
      'Nếu bạn có câu hỏi về chính sách này hoặc muốn thực hiện các quyền ở mục 14, hãy liên hệ nhóm ESMARCH qua email bên dưới. Chúng tôi không nhận yêu cầu cấp cứu qua email: trong nguy hiểm tính mạng, hãy gọi 115.'
    ]
  }
]
