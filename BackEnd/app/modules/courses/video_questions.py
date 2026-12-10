"""Hand-written quiz pools, one per lesson, that follow each lesson's video closely.

Every lesson in `content.py` is one first-aid video from Bệnh viện Hoàn Mỹ Đà Nẵng plus key points ("sections") the
team wrote from it. Each `QuizItem` below tests one fact from that video and its key points: recognition signs, the
steps in order, the counts and numbers, hand and body positions, what not to do, special cases, when to call 115 and
follow-up. Nothing here contradicts the lesson's sections.

An attempt picks a few items from the lesson's pool, one prompt phrasing, one correct-answer phrasing and a few wrong
options per item, then shuffles them, so every prompt must accept every answer phrasing and every wrong option must be
wrong for every prompt.
"""

from dataclasses import dataclass


@dataclass(frozen=True)
class QuizItem:
    key: str  # stable kebab-case id, unique within the lesson; only [a-z0-9-]
    prompts: tuple[str, ...]  # 2–3 phrasings of the same question
    answers: tuple[str, ...]  # 1–2 phrasings of the single correct answer (each correct for every prompt)
    wrong: tuple[str, ...]  # 4–6 wrong options
    explanation: str  # one sentence shown after passing, citing what the video shows


_CHOKING_CONSCIOUS = (
    QuizItem(
        key="recognition-signs",
        prompts=(
            "Dấu hiệu nào cho thấy một người lớn đang bị hóc dị vật làm tắc nghẽn đường thở?",
            "Theo video, người bị dị vật làm tắc đường thở thường có biểu hiện gì?",
        ),
        answers=(
            "Ôm lấy cổ, không nói được, không ho được hoặc khó thở",
            "Tay ôm cổ, không nói, không ho được và thở rất khó khăn",
        ),
        wrong=(
            "Ho to liên tục và vẫn nói được thành câu rõ ràng",
            "Đau đầu dữ dội, sốt cao và rét run",
            "Ngáp liên tục, mắt lim dim và buồn ngủ",
            "Đau bụng âm ỉ, đầy hơi sau khi ăn no",
            "Da nổi mẩn đỏ và ngứa khắp người",
        ),
        explanation="Video cho thấy nạn nhân ôm cổ, không nói và không ho được: đó là dấu hiệu tắc nghẽn đường thở.",
    ),
    QuizItem(
        key="strong-cough",
        prompts=(
            "Nếu người bị hóc vẫn còn ho mạnh được, bạn nên làm gì?",
            "Người bị hóc vẫn ho to và mạnh, cách xử trí phù hợp là gì?",
        ),
        answers=(
            "Khuyến khích họ tiếp tục ho và theo dõi sát",
            "Động viên họ ho mạnh và theo dõi tình trạng",
        ),
        wrong=(
            "Cho họ uống một cốc nước để dị vật trôi xuống",
            "Dùng ngón tay móc sâu vào họng để lấy dị vật",
            "Cho họ nuốt một miếng cơm để đẩy dị vật xuống",
            "Đặt họ nằm ngửa rồi ấn mạnh vào bụng",
            "Bảo họ nín thở thật lâu cho dị vật tự ra",
        ),
        explanation="Video nhắc rằng khi nạn nhân còn ho mạnh được, hãy khuyến khích ho và theo dõi.",
    ),
    QuizItem(
        key="call-115",
        prompts=(
            "Người lớn bị hóc không ho, không nói được: việc cần làm ngay là gì?",
            "Nạn nhân bị hóc không thở được: bạn cần báo cho ai ngay?",
        ),
        answers=("Gọi 115 hoặc nhờ người khác gọi ngay",),
        wrong=(
            "Chờ vài phút xem dị vật có tự trôi xuống không",
            "Dìu nạn nhân tự đi bộ tới bệnh viện gần nhất",
            "Cho nạn nhân nằm xuống giường nghỉ ngơi",
            "Đi tìm người nhà của nạn nhân trước",
            "Đăng lên mạng xã hội hỏi cách xử trí",
        ),
        explanation="Video hướng dẫn gọi 115 hoặc nhờ người khác gọi ngay trong khi bắt đầu xử trí.",
    ),
    QuizItem(
        key="lean-forward",
        prompts=(
            "Khi vỗ lưng cho người lớn bị hóc, người cứu đứng ở đâu và nạn nhân ở tư thế nào?",
            "Tư thế đúng của người cứu và nạn nhân khi vỗ lưng cho người lớn còn tỉnh bị hóc là gì?",
        ),
        answers=(
            "Đứng sau lưng, một tay đỡ ngực cho nạn nhân cúi về trước",
            "Đứng phía sau, đỡ ngực nạn nhân và để họ cúi người ra trước",
        ),
        wrong=(
            "Đứng trước mặt, để nạn nhân ngửa đầu thật xa ra sau",
            "Đặt nạn nhân nằm ngửa trên giường rồi vỗ vào lưng",
            "Để nạn nhân đứng thẳng lưng, ngẩng mặt lên trần nhà",
            "Để nạn nhân nằm nghiêng trên sàn, co gối lên ngực",
            "Bế dốc ngược nạn nhân, đầu chúc xuống đất",
        ),
        explanation="Video cho thấy người cứu đứng sau lưng, đỡ ngực để nạn nhân cúi về trước rồi mới vỗ lưng.",
    ),
    QuizItem(
        key="back-blow-spot",
        prompts=(
            "Khi vỗ lưng cho người lớn bị hóc, dùng phần nào của bàn tay và vỗ vào đâu?",
            "Cách vỗ lưng đúng cho người lớn bị hóc dị vật là gì?",
        ),
        answers=(
            "Dùng gót bàn tay vỗ vào giữa hai bả vai",
            "Vỗ bằng gót bàn tay vào điểm giữa hai xương bả vai",
        ),
        wrong=(
            "Dùng đầu ngón tay gõ nhẹ vào gáy",
            "Dùng nắm tay đấm vào vùng thắt lưng",
            "Dùng mu bàn tay vỗ vào hai bên mạn sườn",
            "Dùng lòng bàn tay xoa tròn quanh cổ",
            "Dùng khuỷu tay thúc vào giữa cột sống lưng dưới",
        ),
        explanation="Video hướng dẫn vỗ bằng gót bàn tay vào giữa hai bả vai của nạn nhân.",
    ),
    QuizItem(
        key="back-blow-count",
        prompts=(
            "Mỗi đợt vỗ lưng cho người lớn bị hóc gồm bao nhiêu cái?",
            "Theo video, vỗ lưng mấy lần trước khi chuyển sang ép bụng?",
        ),
        answers=("5 lần",),
        wrong=("2 lần", "3 lần", "10 lần", "15 lần", "30 lần"),
        explanation="Video hướng dẫn vỗ lưng 5 lần rồi chuyển sang 5 lần ép bụng.",
    ),
    QuizItem(
        key="thrust-fist-position",
        prompts=(
            "Khi ép bụng cho người lớn bị hóc, đặt nắm tay ở vị trí nào?",
            "Vị trí đặt nắm tay đúng khi ép bụng (thủ thuật Heimlich) là ở đâu?",
        ),
        answers=(
            "Phía trên rốn, dưới xương ức",
            "Trên rốn và dưới xương ức của nạn nhân",
        ),
        wrong=(
            "Ngay giữa ngực, trên xương ức",
            "Dưới rốn, sát xương mu",
            "Bên sườn phải, dưới bờ sườn",
            "Trước cổ, ngay chỗ yết hầu",
            "Giữa lưng, ngay trên cột sống",
        ),
        explanation="Video cho thấy nắm tay đặt trên rốn, dưới xương ức khi ép bụng.",
    ),
    QuizItem(
        key="thrust-other-hand",
        prompts=(
            "Khi ép bụng cho người bị hóc, bàn tay còn lại của người cứu làm gì?",
            "Một tay đã nắm lại đặt trên bụng nạn nhân, tay kia đặt thế nào?",
        ),
        answers=(
            "Ôm lấy nắm tay để kéo cùng",
            "Bao lấy nắm tay kia để tăng lực ép",
        ),
        wrong=(
            "Bịt chặt miệng nạn nhân lại",
            "Vỗ liên tục vào lưng nạn nhân",
            "Giữ đầu nạn nhân ngửa ra sau",
            "Đưa vào miệng để móc dị vật",
            "Đè lên vai cho nạn nhân đứng yên",
        ),
        explanation="Video hướng dẫn tay kia ôm lấy nắm tay rồi cùng kéo mạnh.",
    ),
    QuizItem(
        key="thrust-direction",
        prompts=(
            "Khi ép bụng cho người lớn bị hóc, kéo nắm tay theo hướng nào?",
            "Lực ép bụng đúng trong xử trí hóc dị vật có hướng như thế nào?",
        ),
        answers=(
            "Kéo mạnh vào trong và lên trên",
            "Giật mạnh vào trong, hướng lên phía trên",
        ),
        wrong=(
            "Đẩy nhẹ xuống dưới về phía rốn",
            "Ấn thẳng sang hai bên mạn sườn",
            "Kéo ra ngoài rồi xuống dưới",
            "Xoa tròn nhẹ nhàng quanh rốn",
            "Ấn chậm và đều tay xuống dưới",
        ),
        explanation="Video cho thấy người cứu kéo mạnh nắm tay vào trong và lên trên để đẩy dị vật ra.",
    ),
    QuizItem(
        key="after-back-blows",
        prompts=(
            "Đã vỗ lưng 5 lần mà dị vật chưa ra, bước tiếp theo là gì?",
            "Theo video, sau 5 lần vỗ lưng không hiệu quả thì làm gì?",
        ),
        answers=(
            "Ép bụng 5 lần rồi luân phiên lại với vỗ lưng",
            "Chuyển sang 5 lần ép bụng, sau đó lại vỗ lưng",
        ),
        wrong=(
            "Dừng lại và chờ xe cấp cứu tới mới làm tiếp",
            "Cho nạn nhân uống nước rồi tiếp tục vỗ lưng",
            "Dùng ngón tay móc sâu vào họng nạn nhân",
            "Đặt nạn nhân nằm ngửa và thổi ngạt ngay",
            "Bế dốc ngược nạn nhân và lắc thật mạnh",
        ),
        explanation="Video hướng dẫn luân phiên 5 lần vỗ lưng với 5 lần ép bụng.",
    ),
    QuizItem(
        key="until-when",
        prompts=(
            "Luân phiên vỗ lưng và ép bụng cho người bị hóc tới khi nào thì dừng?",
            "Theo video, chu kỳ 5 vỗ lưng – 5 ép bụng được lặp lại cho tới lúc nào?",
        ),
        answers=("Tới khi dị vật ra ngoài hoặc nạn nhân bất tỉnh",),
        wrong=(
            "Chỉ làm đúng một lượt rồi dừng lại chờ",
            "Tới khi người cứu thấy mỏi tay thì nghỉ",
            "Tới khi làm đủ 3 phút thì dừng lại",
            "Chỉ làm hai lượt, sau đó chờ xe cấp cứu",
            "Tới khi nạn nhân đỏ mặt thì dừng",
        ),
        explanation="Video nói rõ: luân phiên cho tới khi dị vật ra hoặc nạn nhân bất tỉnh.",
    ),
    QuizItem(
        key="pregnant-obese",
        prompts=(
            "Người bị hóc là phụ nữ mang thai hoặc người béo phì, bạn làm gì thay cho ép bụng?",
            "Với phụ nữ có thai hoặc người béo phì bị hóc dị vật, kỹ thuật nào thay cho ép bụng?",
        ),
        answers=("Chuyển sang ép ngực thay cho ép bụng", "Ép ngực thay vì ép bụng"),
        wrong=(
            "Ép bụng ở vị trí thấp hơn, dưới rốn",
            "Ép bụng nhẹ tay hơn bình thường",
            "Dùng ngón tay móc họng lấy dị vật",
            "Cho uống nước ấm để dị vật trôi",
            "Đặt nằm ngửa rồi ấn mạnh vào bụng",
        ),
        explanation="Video lưu ý: với phụ nữ mang thai hoặc người béo phì, thay ép bụng bằng ép ngực.",
    ),
    QuizItem(
        key="unconscious",
        prompts=(
            "Nếu người bị hóc trở nên bất tỉnh, bạn cần làm gì?",
            "Nạn nhân hóc dị vật lịm đi, không còn phản ứng: bước tiếp theo là gì?",
        ),
        answers=(
            "Đặt nằm ngửa trên nền cứng và bắt đầu CPR",
            "Cho nằm ngửa trên mặt phẳng cứng rồi tiến hành CPR",
        ),
        wrong=(
            "Đỡ nạn nhân đứng dậy để tiếp tục ép bụng",
            "Đặt nằm nghiêng và chờ nạn nhân tự tỉnh",
            "Đổ nước vào miệng cho dị vật trôi xuống",
            "Đặt lên đệm mềm rồi xoa bóp nhẹ vùng ngực",
            "Bế dốc ngược và vỗ thật mạnh vào lưng",
        ),
        explanation="Video hướng dẫn khi nạn nhân bất tỉnh thì đặt nằm ngửa trên nền cứng và bắt đầu CPR.",
    ),
    QuizItem(
        key="no-blind-finger-sweep",
        prompts=(
            "Khi không nhìn thấy dị vật trong miệng, có nên dùng ngón tay móc họng không?",
            "Có nên móc họng bằng ngón tay khi không nhìn thấy dị vật không?",
        ),
        answers=(
            "Không, móc mù có thể đẩy dị vật vào sâu hơn",
            "Không nên, vì có thể đẩy dị vật xuống sâu hơn",
        ),
        wrong=(
            "Có, móc càng sâu càng dễ lấy ra",
            "Có, nếu dùng hai ngón tay cùng lúc",
            "Có, sau mỗi lượt vỗ lưng nên móc một lần",
            "Có, miễn là nạn nhân vẫn còn tỉnh",
            "Có, nếu người cứu đã rửa tay sạch",
        ),
        explanation="Video lưu ý không dùng ngón tay móc họng khi không nhìn thấy dị vật.",
    ),
)

_CHOKING_SELF = (
    QuizItem(
        key="recognize-need",
        prompts=(
            "Khi nào bạn cần tự xử trí hóc dị vật ngay khi đang ở một mình?",
            "Dấu hiệu nào cho thấy bạn đang bị dị vật làm tắc đường thở và phải tự xử trí?",
        ),
        answers=(
            "Không nói được, không ho được và khó thở",
            "Không thể nói, không ho ra được và thở rất khó",
        ),
        wrong=(
            "Chỉ thấy hơi vướng họng nhưng vẫn nói to được",
            "Hắt hơi liên tục vài lần sau khi ăn",
            "Ho khan nhẹ vào buổi sáng khi thức dậy",
            "Đau răng khi nhai thức ăn cứng",
            "Ợ hơi nhiều sau một bữa ăn no",
        ),
        explanation="Video dành cho tình huống hóc khiến bạn không nói, không ho được và khó thở mà không có ai giúp.",
    ),
    QuizItem(
        key="first-action",
        prompts=(
            "Khi bị hóc một mình, việc nên làm trước tiên nếu còn làm được là gì?",
            "Theo video, bước đầu tiên khi tự xử trí hóc dị vật một mình là gì?",
        ),
        answers=(
            "Gọi 115 hoặc ra hiệu cho người xung quanh",
            "Gọi 115 hoặc ra dấu nhờ người gần đó giúp",
        ),
        wrong=(
            "Uống thật nhanh một cốc nước cho dị vật trôi",
            "Nằm xuống giường nghỉ và chờ dị vật tự ra",
            "Tự thọc ngón tay vào họng để móc dị vật",
            "Đi tìm thuốc trong tủ thuốc gia đình",
            "Nín thở thật lâu cho dị vật tự bật ra",
        ),
        explanation="Video hướng dẫn gọi 115 hoặc ra hiệu cho người xung quanh nếu bạn còn làm được.",
    ),
    QuizItem(
        key="purpose",
        prompts=(
            "Tự ép bụng khi bị hóc nhằm mục đích gì?",
            "Vì sao tự ép bụng hoặc tì bụng vào lưng ghế giúp ích khi bị hóc?",
        ),
        answers=(
            "Tạo áp lực đẩy khí từ phổi tống dị vật ra ngoài",
            "Tạo lực đẩy khí trong phổi lên để bật dị vật ra",
        ),
        wrong=(
            "Làm dị vật trôi xuống dạ dày cho nhanh",
            "Làm nôn hết thức ăn trong dạ dày ra ngoài",
            "Làm giãn cơ cổ họng để dễ nuốt dị vật",
            "Làm giảm đau bụng do nuốt phải dị vật",
            "Gây đau để kích thích bản thân tỉnh táo",
        ),
        explanation="Video cho thấy lực ép vào bụng trên giúp đẩy dị vật bật ra khỏi đường thở.",
    ),
    QuizItem(
        key="fist-position",
        prompts=(
            "Khi tự ép bụng, bạn đặt nắm tay ở vị trí nào?",
            "Vị trí đặt nắm tay đúng khi tự xử trí hóc bằng cách ép bụng là ở đâu?",
        ),
        answers=(
            "Phía trên rốn, dưới xương ức",
            "Trên rốn và dưới xương ức",
        ),
        wrong=(
            "Ngay giữa ngực, trên xương ức",
            "Dưới rốn, sát xương mu",
            "Bên sườn trái, dưới bờ sườn",
            "Trước cổ, ngay chỗ yết hầu",
            "Hai bên hông, ngang thắt lưng",
        ),
        explanation="Video hướng dẫn đặt nắm tay phía trên rốn, dưới xương ức.",
    ),
    QuizItem(
        key="other-hand",
        prompts=(
            "Khi tự ép bụng, bàn tay còn lại của bạn làm gì?",
            "Một tay đã nắm lại đặt trên bụng, tay kia đặt thế nào khi tự ép bụng?",
        ),
        answers=(
            "Ôm lấy nắm tay đang đặt trên bụng",
            "Bao lấy nắm tay kia để cùng ấn",
        ),
        wrong=(
            "Tự vỗ mạnh vào lưng mình",
            "Bịt mũi lại để tăng áp lực",
            "Đưa vào miệng để móc dị vật",
            "Ấn vào cổ họng để đẩy dị vật",
            "Xoa nhẹ lên ngực cho dễ thở",
        ),
        explanation="Video cho thấy tay kia ôm lấy nắm tay rồi cùng ấn mạnh.",
    ),
    QuizItem(
        key="thrust-direction",
        prompts=(
            "Khi tự ép bụng, bạn ấn theo cách và hướng nào?",
            "Lực tự ép bụng đúng khi bị hóc có đặc điểm gì?",
        ),
        answers=(
            "Ấn mạnh, nhanh vào trong và hướng lên trên",
            "Ấn nhanh và mạnh vào trong, hướng lên phía trên",
        ),
        wrong=(
            "Ấn nhẹ, chậm xuống dưới về phía rốn",
            "Xoa tròn quanh rốn theo chiều kim đồng hồ",
            "Ấn đều sang hai bên mạn sườn",
            "Đấm mạnh vào chính giữa ngực",
            "Ấn chậm, giữ lâu rồi kéo ra ngoài",
        ),
        explanation="Video hướng dẫn ấn mạnh và nhanh vào trong, hướng lên trên.",
    ),
    QuizItem(
        key="repeat-until",
        prompts=(
            "Bạn tự ép bụng bao nhiêu lần thì dừng?",
            "Theo video, động tác tự ép bụng được lặp lại cho tới khi nào?",
        ),
        answers=("Lặp lại cho tới khi dị vật bật ra",),
        wrong=(
            "Chỉ một lần duy nhất rồi chờ",
            "Đúng 2 lần rồi dừng lại",
            "Đúng 30 lần rồi nghỉ 1 phút",
            "Tới khi thấy đau bụng thì dừng",
            "Làm 5 lần rồi chuyển sang uống nước",
        ),
        explanation="Video hướng dẫn lặp lại động tác cho tới khi dị vật bật ra.",
    ),
    QuizItem(
        key="chair-object",
        prompts=(
            "Ngoài dùng tay, bạn có thể tì bụng vào vật gì để tự đẩy dị vật ra?",
            "Khi tự xử trí hóc, vật nào phù hợp để tì bụng tạo lực ép?",
        ),
        answers=(
            "Lưng ghế chắc chắn hoặc mép bàn",
            "Mép bàn hoặc lưng một chiếc ghế vững",
        ),
        wrong=(
            "Gối hoặc đệm mềm trên giường",
            "Cánh cửa đang mở và dễ đung đưa",
            "Ghế xoay có bánh xe dễ trượt",
            "Quả bóng tập thể dục",
            "Thanh vịn cầu thang đã lung lay",
        ),
        explanation="Video cho thấy có thể tì bụng vào lưng ghế chắc chắn hoặc mép bàn.",
    ),
    QuizItem(
        key="lean-forward",
        prompts=(
            "Khi dùng lưng ghế để tự xử trí hóc, tư thế cơ thể đúng là gì?",
            "Bạn đặt người thế nào khi tì bụng vào lưng ghế hoặc mép bàn?",
        ),
        answers=("Cúi người về phía trước", "Gập người ra phía trước"),
        wrong=(
            "Ngửa người ra phía sau",
            "Đứng thẳng, ngẩng mặt lên trần",
            "Nằm ngửa trên mặt ghế",
            "Ngồi tựa lưng vào ghế",
            "Nghiêng hẳn người sang một bên",
        ),
        explanation="Video hướng dẫn cúi người về trước rồi tì bụng vào lưng ghế hoặc mép bàn.",
    ),
    QuizItem(
        key="chair-area",
        prompts=(
            "Khi dùng lưng ghế, vùng nào của cơ thể được tì vào?",
            "Theo video, phần nào của cơ thể ép lên lưng ghế hoặc mép bàn?",
        ),
        answers=(
            "Vùng bụng trên, phía trên rốn",
            "Phần bụng trên, cao hơn rốn",
        ),
        wrong=(
            "Vùng bụng dưới, phía dưới rốn",
            "Vùng ngực, ngay trên xương ức",
            "Vùng cổ, ngay dưới cằm",
            "Vùng hông bên phải",
            "Vùng lưng giữa hai bả vai",
        ),
        explanation="Video cho thấy vùng bụng trên, phía trên rốn, được tì vào lưng ghế hoặc mép bàn.",
    ),
    QuizItem(
        key="chair-force",
        prompts=(
            "Sau khi tì bụng vào lưng ghế, bạn tạo lực ép bằng cách nào?",
            "Làm sao để tạo đủ lực ép khi tì bụng vào mép bàn hoặc lưng ghế?",
        ),
        answers=(
            "Dồn mạnh trọng lượng cơ thể xuống, lặp lại nhiều lần",
            "Dồn sức nặng cơ thể ép mạnh xuống, làm nhiều lần",
        ),
        wrong=(
            "Đứng yên tì nhẹ và chờ dị vật tự ra",
            "Ngửa cổ ra sau và hít vào thật sâu",
            "Xoay người qua lại hai bên liên tục",
            "Ngồi hẳn lên ghế rồi nằm nghỉ một lúc",
            "Nhảy lên rồi ngồi phịch xuống ghế",
        ),
        explanation="Video hướng dẫn dồn mạnh trọng lượng cơ thể xuống để tạo lực ép và lặp lại nhiều lần.",
    ),
    QuizItem(
        key="after-removal",
        prompts=(
            "Sau khi dị vật đã bật ra, bạn nên làm gì tiếp theo?",
            "Tự xử trí thành công và dị vật đã ra ngoài, việc nên làm sau đó là gì?",
        ),
        answers=(
            "Vẫn nên đi khám để kiểm tra tổn thương",
            "Đi khám bác sĩ để kiểm tra có bị tổn thương không",
        ),
        wrong=(
            "Không cần làm gì vì đã hết nguy hiểm",
            "Uống thật nhiều nước đá cho dịu cổ họng",
            "Ăn tiếp ngay bữa ăn còn đang dở",
            "Tiếp tục tự ép bụng thêm vài lần cho chắc",
            "Chỉ cần súc miệng nước muối là đủ",
        ),
        explanation="Video nhắc: sau khi dị vật ra vẫn nên đi khám để kiểm tra tổn thương.",
    ),
)

_INFANT_MILK_ASPIRATION = (
    QuizItem(
        key="back-blow-position",
        prompts=(
            "Khi vỗ lưng cho trẻ dưới 1 tuổi bị sặc sữa, đặt trẻ ở tư thế nào?",
            "Theo video, tư thế đúng của trẻ nhũ nhi khi được vỗ lưng là gì?",
        ),
        answers=(
            "Nằm sấp dọc theo cẳng tay, đầu thấp hơn thân",
            "Nằm sấp trên cẳng tay người lớn, đầu thấp hơn người",
        ),
        wrong=(
            "Nằm ngửa trên giường, đầu kê gối cao",
            "Bế đứng thẳng, đầu tựa lên vai người lớn",
            "Nằm sấp trên cẳng tay, đầu cao hơn thân",
            "Ngồi thẳng trên đùi, ngửa đầu ra sau",
            "Dốc ngược hai chân lên trời rồi lắc mạnh",
        ),
        explanation="Video cho thấy trẻ nằm sấp dọc cẳng tay người lớn, đầu thấp hơn thân.",
    ),
    QuizItem(
        key="head-lower",
        prompts=(
            "Vì sao cần giữ đầu trẻ thấp hơn thân khi vỗ lưng và ấn ngực?",
            "Giữ đầu trẻ thấp khi xử trí sặc sữa có tác dụng gì?",
        ),
        answers=(
            "Để sữa hoặc dị vật dễ chảy ra ngoài theo trọng lực",
            "Giúp sữa, dị vật thoát ra ngoài nhờ trọng lực",
        ),
        wrong=(
            "Để trẻ dễ ngủ lại sau khi bị sặc",
            "Để người lớn dễ nhìn thấy mặt trẻ",
            "Để trẻ dễ nuốt sữa xuống dạ dày",
            "Để trẻ không khóc khi bị vỗ lưng",
            "Để trẻ dễ bú tiếp ngay sau đó",
        ),
        explanation="Video giữ đầu trẻ thấp hơn thân suốt khi vỗ lưng và ấn ngực để sữa, dị vật dễ ra ngoài.",
    ),
    QuizItem(
        key="support-jaw",
        prompts=(
            "Khi trẻ nằm sấp trên cẳng tay, bàn tay người cứu giữ trẻ ở đâu?",
            "Theo video, bàn tay đỡ trẻ đặt ở vị trí nào khi vỗ lưng?",
        ),
        answers=(
            "Đỡ lấy hàm của trẻ",
            "Giữ lấy phần hàm dưới của trẻ",
        ),
        wrong=(
            "Bóp nhẹ vào hai bên cổ trẻ",
            "Bịt kín miệng trẻ lại",
            "Nắm chặt hai cổ chân trẻ",
            "Đè lên gáy cho đầu trẻ cúi thấp",
            "Ấn vào bụng trẻ cho sữa trào ra",
        ),
        explanation="Video cho thấy bàn tay người cứu đỡ lấy hàm trẻ, không bóp vào cổ.",
    ),
    QuizItem(
        key="back-blows",
        prompts=(
            "Vỗ lưng cho trẻ dưới 1 tuổi bị sặc sữa đúng cách là thế nào?",
            "Theo video, người cứu vỗ lưng trẻ nhũ nhi bằng gì, ở đâu và mấy lần?",
        ),
        answers=(
            "Dùng gót bàn tay vỗ 5 lần vào giữa hai bả vai",
            "Vỗ 5 cái bằng gót bàn tay vào giữa hai bả vai",
        ),
        wrong=(
            "Dùng cả bàn tay vỗ liên tục vào mông trẻ",
            "Dùng nắm tay đấm 5 lần vào thắt lưng",
            "Dùng đầu ngón tay gõ nhẹ vào gáy trẻ",
            "Dùng gót bàn tay vỗ 30 lần vào thắt lưng",
            "Dùng lòng bàn tay xoa tròn nhẹ khắp lưng",
        ),
        explanation="Video hướng dẫn dùng gót bàn tay vỗ 5 lần vào giữa hai bả vai trẻ.",
    ),
    QuizItem(
        key="turn-over",
        prompts=(
            "Sau 5 lần vỗ lưng mà trẻ vẫn chưa thở lại được, bước tiếp theo là gì?",
            "Theo video, vỗ lưng xong thì làm gì tiếp với trẻ bị sặc?",
        ),
        answers=(
            "Lật trẻ nằm ngửa, đầu vẫn thấp, rồi ấn ngực 5 lần",
            "Lật ngửa trẻ, giữ đầu thấp và ấn ngực 5 lần",
        ),
        wrong=(
            "Lật ngửa trẻ rồi ép bụng 5 lần như người lớn",
            "Bế trẻ đứng thẳng lên và cho bú tiếp cho dịu",
            "Dùng ngón tay móc sâu vào họng trẻ lấy sữa ra",
            "Lắc mạnh người trẻ để sữa văng ra ngoài",
            "Cho trẻ uống vài thìa nước cho trôi sữa",
        ),
        explanation="Video cho thấy sau 5 lần vỗ lưng, trẻ được lật ngửa, đầu vẫn thấp, rồi ấn ngực 5 lần.",
    ),
    QuizItem(
        key="chest-fingers",
        prompts=(
            "Khi ấn ngực cho trẻ dưới 1 tuổi bị sặc, người cứu dùng gì để ấn?",
            "Theo video, ấn ngực trẻ nhũ nhi được thực hiện bằng gì?",
        ),
        answers=("2 ngón tay", "Hai ngón tay"),
        wrong=(
            "Cả hai bàn tay chồng lên nhau",
            "Gót của một bàn tay",
            "Nắm tay",
            "Khuỷu tay",
            "Lòng bàn tay xoa tròn",
        ),
        explanation="Video cho thấy người cứu dùng 2 ngón tay để ấn ngực trẻ.",
    ),
    QuizItem(
        key="chest-spot",
        prompts=(
            "Vị trí ấn ngực cho trẻ dưới 1 tuổi bị sặc là ở đâu?",
            "Theo video, đặt 2 ngón tay ở đâu khi ấn ngực cho trẻ nhũ nhi?",
        ),
        answers=(
            "Giữa ngực, ngay dưới đường nối hai núm vú",
            "Chính giữa ngực, ngay dưới đường nối hai đầu vú",
        ),
        wrong=(
            "Vùng bụng, ngay phía trên rốn",
            "Bên ngực trái, ngay trên tim",
            "Giữa ngực, sát dưới cổ trẻ",
            "Hai bên mạn sườn của trẻ",
            "Mỏm cuối xương ức, sát vùng bụng",
        ),
        explanation="Video hướng dẫn ấn vào giữa ngực, ngay dưới đường nối hai núm vú.",
    ),
    QuizItem(
        key="chest-count",
        prompts=(
            "Mỗi đợt ấn ngực cho trẻ dưới 1 tuổi bị sặc gồm bao nhiêu lần?",
            "Theo video, sau khi lật ngửa trẻ thì ấn ngực mấy lần?",
        ),
        answers=("5 lần",),
        wrong=("2 lần", "10 lần", "15 lần", "30 lần", "1 lần thật mạnh"),
        explanation="Video hướng dẫn ấn ngực 5 lần rồi lặp lại cùng 5 lần vỗ lưng.",
    ),
    QuizItem(
        key="until-when",
        prompts=(
            "Lặp lại 5 vỗ lưng và 5 ấn ngực cho trẻ tới khi nào?",
            "Theo video, khi nào thì dừng chu kỳ vỗ lưng – ấn ngực cho trẻ bị sặc?",
        ),
        answers=(
            "Tới khi trẻ khóc, ho hoặc thở lại được",
            "Khi trẻ khóc được, ho được hoặc thở lại",
        ),
        wrong=(
            "Làm đúng một lượt là dừng",
            "Tới khi trẻ ngủ thiếp đi",
            "Tới khi người lớn thấy mỏi tay",
            "Chỉ trong 10 giây đầu rồi dừng",
            "Tới khi trẻ lả đi và nằm im",
        ),
        explanation="Video hướng dẫn lặp lại cho tới khi trẻ khóc, ho hoặc thở lại được.",
    ),
    QuizItem(
        key="no-abdominal-thrusts",
        prompts=(
            "Có được ép bụng cho trẻ dưới 1 tuổi bị sặc hoặc hóc không?",
            "Theo video, kỹ thuật ép bụng có dùng cho trẻ dưới 1 tuổi không?",
        ),
        answers=(
            "Không, chỉ vỗ lưng và ấn ngực",
            "Không được ép bụng ở trẻ dưới 1 tuổi",
        ),
        wrong=(
            "Có, nhưng ép nhẹ tay hơn người lớn",
            "Có, nếu vỗ lưng không hiệu quả",
            "Có, ép bụng 5 lần sau mỗi lần vỗ lưng",
            "Có, nếu trẻ đã trên 6 tháng tuổi",
            "Có, khi trẻ vẫn còn khóc to",
        ),
        explanation="Video lưu ý không ép bụng ở trẻ dưới 1 tuổi, chỉ vỗ lưng và ấn ngực.",
    ),
    QuizItem(
        key="unresponsive",
        prompts=(
            "Nếu trẻ bị sặc lả đi, không còn phản ứng, bạn cần làm gì?",
            "Trẻ nhũ nhi bị sặc trở nên mềm nhũn, không đáp ứng: bước tiếp theo là gì?",
        ),
        answers=(
            "Gọi 115 và bắt đầu CPR cho trẻ nhũ nhi",
            "Gọi 115 rồi tiến hành CPR cho trẻ nhỏ ngay",
        ),
        wrong=(
            "Tiếp tục cho trẻ bú để trẻ tỉnh lại",
            "Để trẻ nằm yên ngủ và theo dõi thêm",
            "Lắc mạnh người trẻ cho tới khi tỉnh",
            "Xoa dầu gió lên ngực trẻ và chờ",
            "Ép bụng trẻ thật mạnh cho sữa ra",
        ),
        explanation="Video nhắc: trẻ lả đi, không phản ứng thì gọi 115 và bắt đầu CPR cho trẻ nhũ nhi.",
    ),
    QuizItem(
        key="burp-after-feed",
        prompts=(
            "Sau mỗi cữ bú, nên làm gì để phòng trẻ bị sặc sữa?",
            "Theo video, việc nào giúp phòng ngừa sặc sữa sau khi trẻ bú xong?",
        ),
        answers=(
            "Cho trẻ ợ hơi sau mỗi cữ bú",
            "Bế trẻ cho ợ hơi sau khi bú xong",
        ),
        wrong=(
            "Đặt trẻ nằm ngửa ngủ ngay sau khi bú",
            "Cho trẻ uống thêm nước sau mỗi cữ bú",
            "Lắc nhẹ người trẻ cho sữa mau tiêu",
            "Cho trẻ nằm sấp ngủ ngay sau khi bú",
            "Cho trẻ bú thêm thật nhanh cho no lâu",
        ),
        explanation="Video hướng dẫn cho trẻ ợ hơi sau mỗi cữ bú để phòng sặc sữa.",
    ),
    QuizItem(
        key="no-flat-feeding",
        prompts=(
            "Để phòng sặc sữa, không nên cho trẻ bú khi trẻ đang ở tư thế nào?",
            "Theo video, tư thế bú nào dễ gây sặc sữa và cần tránh?",
        ),
        answers=("Nằm thẳng", "Đang nằm thẳng trên giường"),
        wrong=(
            "Bế nghiêng, đầu cao hơn bụng",
            "Nửa ngồi, đầu và lưng được đỡ",
            "Bế trên tay, đầu kê trên khuỷu tay",
            "Ngồi trong lòng mẹ, lưng được đỡ thẳng",
        ),
        explanation="Video nhắc không cho trẻ bú khi đang nằm thẳng để phòng sặc sữa.",
    ),
)

_RESCUE_BREATHING = (
    QuizItem(
        key="brain-minutes",
        prompts=(
            "Não có thể bắt đầu bị tổn thương sau khoảng bao lâu thiếu oxy?",
            "Theo video, sau bao lâu thiếu oxy thì não bắt đầu tổn thương?",
        ),
        answers=("Khoảng 4–6 phút", "Chừng 4 đến 6 phút"),
        wrong=("Khoảng 10 giây", "Khoảng 30 giây", "Khoảng 15–20 phút", "Khoảng 1 giờ", "Sau 24 giờ"),
        explanation="Video nhấn mạnh não có thể bắt đầu tổn thương sau khoảng 4–6 phút thiếu oxy.",
    ),
    QuizItem(
        key="when-to-start",
        prompts=(
            "Khi nào cần bắt đầu cấp cứu hô hấp và ép ngực ngay?",
            "Theo video, dấu hiệu nào cho thấy cần cấp cứu ngay cho người lớn?",
        ),
        answers=(
            "Nạn nhân không phản ứng và không thở bình thường",
            "Khi nạn nhân không đáp ứng, không thở bình thường",
        ),
        wrong=(
            "Nạn nhân tỉnh táo nhưng kêu mệt",
            "Nạn nhân vẫn ho và nói chuyện được",
            "Nạn nhân đang ngủ và thở đều",
            "Nạn nhân chỉ bị chảy máu cam nhẹ",
            "Nạn nhân than chóng mặt thoáng qua",
        ),
        explanation="Video hướng dẫn cấp cứu ngay khi nạn nhân không phản ứng và không thở bình thường.",
    ),
    QuizItem(
        key="call-aed",
        prompts=(
            "Phát hiện người lớn không phản ứng, không thở bình thường: bạn cần làm gì đầu tiên?",
            "Theo video, việc cần làm ngay khi gặp nạn nhân ngừng thở là gì?",
        ),
        answers=(
            "Gọi 115 và nhờ người lấy máy AED",
            "Gọi 115, nhờ người khác mang máy AED tới",
        ),
        wrong=(
            "Chờ vài phút xem nạn nhân có tự tỉnh",
            "Đổ nước vào miệng cho nạn nhân tỉnh",
            "Đỡ nạn nhân ngồi dậy và quạt mát",
            "Đi tìm người nhà nạn nhân trước",
            "Tát mạnh vào mặt cho nạn nhân tỉnh",
        ),
        explanation="Video hướng dẫn gọi 115 và nhờ người lấy AED trước khi bắt đầu cấp cứu.",
    ),
    QuizItem(
        key="open-airway",
        prompts=(
            "Trước khi thổi ngạt, khai thông đường thở cho nạn nhân bằng cách nào?",
            "Theo video, động tác khai thông đường thở trước khi thổi ngạt là gì?",
        ),
        answers=("Ngửa đầu, nâng cằm", "Ngửa đầu nạn nhân ra sau và nâng cằm lên"),
        wrong=(
            "Cúi gập đầu xuống sát ngực",
            "Kê gối cao dưới đầu nạn nhân",
            "Nghiêng đầu và ấn cằm xuống",
            "Để nguyên tư thế, không cần chỉnh",
            "Đẩy cằm xuống để há miệng thật to",
        ),
        explanation="Video cho thấy người cứu ngửa đầu, nâng cằm để khai thông đường thở.",
    ),
    QuizItem(
        key="seal-mouth",
        prompts=(
            "Khi thổi ngạt miệng–miệng, bạn làm gì với mũi và miệng nạn nhân?",
            "Theo video, thổi ngạt đúng cách cần làm gì với mũi và miệng?",
        ),
        answers=(
            "Bịt mũi nạn nhân, áp kín miệng mình lên miệng họ",
            "Bịt mũi lại và áp kín miệng lên miệng nạn nhân",
        ),
        wrong=(
            "Để hở mũi cho khí thoát ra bớt",
            "Chỉ chạm nhẹ môi, để hở hai bên khóe miệng",
            "Thổi từ xa khoảng 10 cm vào miệng nạn nhân",
            "Ấn mạnh vào bụng nạn nhân trong lúc thổi",
            "Bịt miệng nạn nhân và thổi vào tai",
        ),
        explanation="Video hướng dẫn bịt mũi nạn nhân và áp kín miệng mình lên miệng nạn nhân khi thổi.",
    ),
    QuizItem(
        key="breath-count",
        prompts=(
            "Mỗi lượt thổi ngạt cho người lớn gồm mấy lần thổi?",
            "Theo video, sau mỗi đợt ép ngực bạn thổi ngạt bao nhiêu lần?",
        ),
        answers=("2 lần", "Hai lần"),
        wrong=("1 lần", "5 lần", "10 lần", "15 lần", "30 lần"),
        explanation="Video hướng dẫn thổi 2 lần sau mỗi 30 lần ép ngực.",
    ),
    QuizItem(
        key="breath-duration",
        prompts=(
            "Mỗi lần thổi ngạt cho người lớn kéo dài khoảng bao lâu?",
            "Theo video, thời gian cho một lần thổi ngạt là bao nhiêu?",
        ),
        answers=("Khoảng 1 giây",),
        wrong=(
            "Khoảng 5 giây",
            "Khoảng 10 giây",
            "Khoảng 3 giây",
            "Càng lâu càng tốt, tới khi hết hơi",
            "Chỉ phụt thật nhanh chưa tới 0,1 giây",
        ),
        explanation="Video hướng dẫn mỗi lần thổi kéo dài khoảng 1 giây.",
    ),
    QuizItem(
        key="chest-rise",
        prompts=(
            "Dấu hiệu nào cho thấy lần thổi ngạt có hiệu quả?",
            "Khi thổi ngạt, bạn cần quan sát thấy điều gì?",
        ),
        answers=("Lồng ngực nạn nhân nhô lên", "Ngực nạn nhân phồng lên rõ"),
        wrong=(
            "Bụng nạn nhân phình to ra",
            "Hai má nạn nhân phồng lên",
            "Mặt nạn nhân đỏ bừng lên",
            "Nghe khí thoát ra ồ ạt từ mũi",
            "Nạn nhân mở mắt ngay lập tức",
        ),
        explanation="Video nhắc nhìn thấy lồng ngực nhô lên sau mỗi lần thổi.",
    ),
    QuizItem(
        key="ratio",
        prompts=(
            "Tỉ lệ phối hợp ép ngực và thổi ngạt cho người lớn là bao nhiêu?",
            "Theo video, một chu kỳ cấp cứu cho người lớn gồm những gì?",
        ),
        answers=("30 lần ép ngực rồi 2 lần thổi", "Ép ngực 30 lần, sau đó thổi 2 lần"),
        wrong=(
            "15 lần ép ngực rồi 1 lần thổi",
            "5 lần ép ngực rồi 1 lần thổi",
            "30 lần ép ngực rồi 5 lần thổi",
            "2 lần ép ngực rồi 30 lần thổi",
            "10 lần ép ngực rồi 2 lần thổi",
        ),
        explanation="Video hướng dẫn 30 lần ép ngực rồi 2 lần thổi, lặp lại liên tục.",
    ),
    QuizItem(
        key="compression-depth",
        prompts=(
            "Ép ngực cho người lớn cần ép sâu khoảng bao nhiêu?",
            "Theo video, độ lún của lồng ngực khi ép tim cho người lớn là bao nhiêu?",
        ),
        answers=("5–6 cm", "Khoảng 5 đến 6 cm"),
        wrong=("1–2 cm", "2–3 cm", "8–10 cm", "Khoảng 15 cm", "Ấn nhẹ, không cần lún"),
        explanation="Video hướng dẫn ép ngực sâu 5–6 cm.",
    ),
    QuizItem(
        key="compression-rate",
        prompts=(
            "Tốc độ ép ngực cho người lớn là bao nhiêu lần mỗi phút?",
            "Theo video, nhịp ép ngực đúng khi cấp cứu người lớn là bao nhiêu?",
        ),
        answers=("100–120 lần/phút", "Từ 100 đến 120 lần mỗi phút"),
        wrong=("10–20 lần/phút", "30–40 lần/phút", "60–80 lần/phút", "150–180 lần/phút", "200–220 lần/phút"),
        explanation="Video hướng dẫn ép ngực với tốc độ 100–120 lần/phút.",
    ),
    QuizItem(
        key="keep-cycling",
        prompts=(
            "Sau một chu kỳ 30 lần ép ngực và 2 lần thổi, bạn làm gì tiếp?",
            "Theo video, chu kỳ ép ngực và thổi ngạt được thực hiện thế nào sau lượt đầu?",
        ),
        answers=(
            "Lặp lại liên tục chu kỳ ép ngực và thổi ngạt",
            "Tiếp tục lặp lại chu kỳ, không dừng lâu",
        ),
        wrong=(
            "Dừng hẳn nếu nạn nhân chưa tỉnh lại",
            "Nghỉ 5 phút rồi mới làm chu kỳ mới",
            "Chuyển sang chỉ thổi ngạt, không ép ngực",
            "Đỡ nạn nhân ngồi dậy cho uống nước",
            "Đặt nằm nghiêng rồi rời đi tìm người",
        ),
        explanation="Video hướng dẫn lặp lại liên tục chu kỳ 30 lần ép ngực và 2 lần thổi.",
    ),
    QuizItem(
        key="hands-only",
        prompts=(
            "Nếu chưa được huấn luyện hoặc không muốn thổi ngạt, bạn nên làm gì?",
            "Người chưa học thổi ngạt gặp nạn nhân ngừng thở thì nên làm gì?",
        ),
        answers=(
            "Ép ngực liên tục, không cần thổi ngạt",
            "Chỉ ép ngực liên tục cho tới khi có hỗ trợ",
        ),
        wrong=(
            "Không làm gì, chỉ đứng chờ xe cấp cứu",
            "Chỉ thổi ngạt, không cần ép ngực",
            "Ép ngực vài lần rồi dừng lại chờ",
            "Đỡ nạn nhân ngồi dậy và vỗ lưng",
            "Xoa dầu nóng lên ngực nạn nhân",
        ),
        explanation="Video nói rõ: chưa được huấn luyện hoặc không muốn thổi ngạt thì ép ngực liên tục.",
    ),
)

_BLEEDING_WOUNDS = (
    QuizItem(
        key="venous-blood",
        prompts=(
            "Chảy máu tĩnh mạch có đặc điểm gì?",
            "Theo video, máu từ tĩnh mạch chảy ra trông như thế nào?",
        ),
        answers=("Đỏ sẫm, chảy đều và liên tục", "Màu đỏ thẫm, chảy ra đều, liên tục"),
        wrong=(
            "Đỏ tươi, phun thành tia theo nhịp mạch",
            "Vàng nhạt, rỉ ra từng giọt nhỏ",
            "Trong suốt, lẫn nhiều bọt khí",
            "Đen kịt và đông lại ngay lập tức",
            "Hồng nhạt, chỉ chảy khi cử động",
        ),
        explanation="Video phân biệt máu tĩnh mạch đỏ sẫm, chảy đều và liên tục.",
    ),
    QuizItem(
        key="arterial-blood",
        prompts=(
            "Chảy máu động mạch có đặc điểm gì?",
            "Theo video, máu từ động mạch chảy ra trông như thế nào?",
        ),
        answers=("Đỏ tươi, phun thành tia theo nhịp mạch", "Màu đỏ tươi, vọt thành tia theo nhịp tim"),
        wrong=(
            "Đỏ sẫm, chảy đều và liên tục",
            "Vàng nhạt, rỉ ra từng giọt nhỏ",
            "Trong suốt, lẫn nhiều bọt khí",
            "Đen kịt và đông lại ngay lập tức",
            "Hồng nhạt, chỉ chảy khi cử động",
        ),
        explanation="Video phân biệt máu động mạch đỏ tươi, phun thành tia theo nhịp mạch.",
    ),
    QuizItem(
        key="more-dangerous",
        prompts=(
            "Loại chảy máu nào nguy hiểm hơn, cần xử trí khẩn cấp hơn?",
            "Theo video, kiểu chảy máu nào nguy hiểm hơn?",
        ),
        answers=("Chảy máu động mạch", "Máu động mạch phun thành tia"),
        wrong=(
            "Chảy máu tĩnh mạch",
            "Rỉ máu từ vết xước nông",
            "Chảy máu chân răng khi đánh răng",
            "Rỉ máu từ vết muỗi đốt",
            "Máu đỏ sẫm chảy đều, liên tục",
        ),
        explanation="Video nhấn mạnh chảy máu động mạch, phun thành tia, nguy hiểm hơn.",
    ),
    QuizItem(
        key="protect-hands",
        prompts=(
            "Trước khi ép lên vết thương chảy máu, người sơ cứu nên chuẩn bị gì?",
            "Theo video, bạn dùng gì để ấn lên vết thương đang chảy máu?",
        ),
        answers=("Đeo găng hoặc dùng lớp vải sạch", "Găng tay hoặc một miếng vải sạch"),
        wrong=(
            "Rắc thuốc lá hoặc bột cà phê lên vết thương",
            "Bôi kem đánh răng lên vết thương",
            "Thổi vào vết thương cho nhanh khô",
            "Đắp lá cây giã nát lên vết thương",
            "Dùng giấy báo cũ để ấn lên vết thương",
        ),
        explanation="Video hướng dẫn đeo găng hoặc dùng lớp vải sạch trước khi ấn lên vết thương.",
    ),
    QuizItem(
        key="direct-pressure",
        prompts=(
            "Cách cầm máu cơ bản được hướng dẫn trong video là gì?",
            "Khi vết thương đang chảy máu, việc cầm máu cần làm ngay là gì?",
        ),
        answers=(
            "Ấn chặt trực tiếp và liên tục lên vết thương",
            "Ép chặt trực tiếp lên vết thương, không ngắt quãng",
        ),
        wrong=(
            "Buộc garô ngay phía trên mọi vết thương",
            "Rửa vết thương dưới vòi nước chảy mạnh",
            "Để máu chảy tự do cho sạch vi khuẩn",
            "Ấn nhẹ rồi thả ra liên tục để kiểm tra",
            "Bôi dầu gió xung quanh miệng vết thương",
        ),
        explanation="Video cho thấy ấn chặt trực tiếp và liên tục lên vết thương là cách cầm máu chính.",
    ),
    QuizItem(
        key="soaked-gauze",
        prompts=(
            "Máu thấm qua lớp gạc đang ép trên vết thương, bạn làm gì?",
            "Theo video, khi gạc đã ướt đẫm máu thì xử trí thế nào?",
        ),
        answers=(
            "Chồng thêm lớp gạc mới lên trên và tiếp tục ép",
            "Đặt thêm gạc mới lên trên, giữ nguyên lớp cũ và ép tiếp",
        ),
        wrong=(
            "Bóc lớp gạc đang thấm máu ra rồi thay gạc mới",
            "Bỏ hết gạc ra để xem lại vết thương",
            "Ngừng ép và chờ máu tự đông lại",
            "Rửa sạch vết thương rồi đắp lại gạc",
            "Thả tay ra một lúc cho máu chảy bớt",
        ),
        explanation="Video hướng dẫn chồng thêm gạc mới, không bóc lớp gạc đang ép.",
    ),
    QuizItem(
        key="why-keep-gauze",
        prompts=(
            "Vì sao không nên bóc lớp gạc đang ép trên vết thương?",
            "Bóc lớp gạc thấm máu ra khỏi vết thương có thể gây hại gì?",
        ),
        answers=(
            "Có thể làm bong cục máu đông, máu chảy lại",
            "Làm bong cục máu đông đang hình thành, máu lại chảy",
        ),
        wrong=(
            "Vì gạc cũ có tác dụng diệt khuẩn",
            "Vì bóc ra sẽ làm nạn nhân ngất ngay",
            "Vì gạc thấm máu giúp sẹo lành đẹp hơn",
            "Vì gạc là vật dụng rất đắt tiền",
            "Vì bóc gạc khiến vết thương to ra gấp đôi",
        ),
        explanation="Video dặn không bóc lớp đang ép, vì làm vậy có thể làm bong cục máu đông và máu chảy lại.",
    ),
    QuizItem(
        key="elevate-limb",
        prompts=(
            "Khi nào nên nâng cao chi bị thương đang chảy máu?",
            "Theo video, nâng cao tay hoặc chân bị thương khi nào?",
        ),
        answers=("Khi không nghi ngờ gãy xương", "Khi không có dấu hiệu nghi gãy xương"),
        wrong=(
            "Khi nghi ngờ gãy xương ở chi đó",
            "Chỉ khi máu đã ngừng chảy hẳn",
            "Chỉ khi vết thương ở bụng hoặc ngực",
            "Chỉ sau khi đã đặt garô xong",
            "Không bao giờ được nâng cao chi",
        ),
        explanation="Video hướng dẫn nâng cao chi bị thương nếu không nghi gãy xương.",
    ),
    QuizItem(
        key="call-115",
        prompts=(
            "Với vết thương chảy máu, khi nào cần gọi 115?",
            "Theo video, dấu hiệu nào cho thấy phải gọi 115 ngay?",
        ),
        answers=(
            "Máu chảy nhiều, nạn nhân tái lạnh hoặc lơ mơ",
            "Khi chảy máu nhiều, da tái lạnh hay nạn nhân lơ mơ",
        ),
        wrong=(
            "Chỉ khi vết thương dài trên 20 cm",
            "Chỉ khi máu đã ngừng chảy hẳn",
            "Khi có vết xước nhỏ rỉ vài giọt máu",
            "Chỉ khi chính nạn nhân yêu cầu",
            "Khi máu đã đông lại sau vài phút ép",
        ),
        explanation="Video nhắc gọi 115 khi máu chảy nhiều, nạn nhân tái lạnh hoặc lơ mơ.",
    ),
    QuizItem(
        key="tourniquet-when",
        prompts=(
            "Khi nào mới được dùng garô để cầm máu?",
            "Theo video, garô chỉ dùng trong trường hợp nào?",
        ),
        answers=(
            "Chảy máu tay chân đe dọa tính mạng, ép trực tiếp không cầm được",
            "Khi máu ở tay chân chảy nguy kịch mà ép trực tiếp không cầm được",
        ),
        wrong=(
            "Với mọi vết thương chảy máu ở tay chân",
            "Ngay từ đầu, trước khi thử ép trực tiếp",
            "Khi chảy máu ở vùng cổ hoặc ngực",
            "Khi vết thương chỉ rỉ máu nhẹ",
            "Khi nạn nhân than đau nhiều ở vết thương",
        ),
        explanation=(
            "Video nói chỉ dùng garô khi chảy máu ở tay chân đe dọa tính mạng mà ép trực tiếp không cầm được."
        ),
    ),
    QuizItem(
        key="tourniquet-time",
        prompts=(
            "Sau khi đặt garô, cần ghi lại thông tin gì?",
            "Theo video, điều gì phải được ghi lại khi đặt garô?",
        ),
        answers=("Thời điểm đặt garô", "Giờ đặt garô"),
        wrong=(
            "Màu sắc của dây garô",
            "Chiều dài của vết thương",
            "Số lớp gạc đã sử dụng",
            "Nhiệt độ ngoài trời lúc đó",
            "Chiều cao của nạn nhân",
        ),
        explanation="Video nhắc ghi lại thời điểm đặt garô.",
    ),
    QuizItem(
        key="keep-warm",
        prompts=(
            "Trong khi chờ trợ giúp, chăm sóc nạn nhân chảy máu nặng thế nào?",
            "Theo video, nạn nhân mất máu nhiều nên được giữ ra sao khi chờ cấp cứu?",
        ),
        answers=("Giữ nạn nhân ấm và nằm yên", "Giữ ấm cho nạn nhân và để họ nằm yên"),
        wrong=(
            "Cho nạn nhân đi lại cho máu lưu thông",
            "Cho nạn nhân uống rượu để ấm người",
            "Cởi bớt quần áo và quạt mát liên tục",
            "Cho nạn nhân tự đi bộ tới bệnh viện",
            "Chườm đá lạnh lên khắp người nạn nhân",
        ),
        explanation="Video hướng dẫn giữ nạn nhân ấm và nằm yên trong khi chờ trợ giúp.",
    ),
)

_FAINTING = (
    QuizItem(
        key="warning-signs",
        prompts=(
            "Dấu hiệu nào báo trước một người sắp bị ngất?",
            "Theo video, người sắp choáng ngất thường có biểu hiện gì?",
        ),
        answers=(
            "Chóng mặt, da tái, vã mồ hôi, nhìn mờ, buồn nôn",
            "Choáng váng, tái da, đổ mồ hôi, mờ mắt và buồn nôn",
        ),
        wrong=(
            "Mặt đỏ bừng, nói nhiều và cười to",
            "Sốt cao, nổi ban đỏ khắp người",
            "Đau răng, chảy nước mũi trong",
            "Ho có đờm và hắt hơi liên tục",
            "Ngứa mắt, chảy nước mắt sống",
        ),
        explanation="Video liệt kê dấu hiệu báo trước: chóng mặt, da tái, vã mồ hôi, nhìn mờ, buồn nôn.",
    ),
    QuizItem(
        key="sit-or-lie-down",
        prompts=(
            "Khi thấy một người có dấu hiệu sắp ngất, bạn nên làm gì?",
            "Theo video, việc đầu tiên khi ai đó chóng mặt, tái da sắp ngất là gì?",
        ),
        answers=(
            "Giúp người đó ngồi hoặc nằm xuống ngay",
            "Đỡ người đó ngồi xuống hoặc nằm xuống ngay",
        ),
        wrong=(
            "Bảo họ đứng thẳng, hít sâu và đi tiếp",
            "Cho họ chạy bộ vài vòng cho máu lưu thông",
            "Để họ tự đi vào nhà vệ sinh một mình",
            "Tát nhẹ vào mặt cho họ tỉnh táo",
            "Đưa họ leo lên tầng cao cho thoáng",
        ),
        explanation="Video hướng dẫn giúp người có dấu hiệu sắp ngất ngồi hoặc nằm xuống ngay.",
    ),
    QuizItem(
        key="why-sit-down",
        prompts=(
            "Vì sao cần cho người sắp ngất ngồi hoặc nằm xuống ngay?",
            "Cho người có dấu hiệu sắp ngất ngồi hoặc nằm xuống nhằm mục đích gì?",
        ),
        answers=("Để tránh ngã gây chấn thương", "Tránh để họ ngã đập đầu, bị thương"),
        wrong=(
            "Để họ ngủ một giấc cho lại sức",
            "Để dễ cho họ uống nước đường",
            "Để người xung quanh dễ vây quanh hỏi han",
            "Để tiện xoa dầu gió lên mặt họ",
            "Để họ ngừng thở cho đỡ mệt",
        ),
        explanation="Video giải thích cho ngồi hoặc nằm xuống ngay là để tránh ngã.",
    ),
    QuizItem(
        key="lying-position",
        prompts=(
            "Khi nạn nhân đã ngất, đặt nạn nhân nằm theo tư thế nào?",
            "Theo video, tư thế đúng cho người bị ngất là gì?",
        ),
        answers=("Nằm ngửa, kê cao chân", "Nằm ngửa và kê chân lên cao"),
        wrong=(
            "Nằm sấp, úp mặt xuống sàn",
            "Ngồi thẳng trên ghế, đầu ngửa ra sau",
            "Nằm ngửa, kê gối cao dưới đầu",
            "Dựng đứng dậy và dìu đi lại",
            "Nằm ngửa, chân thấp hơn đầu",
        ),
        explanation="Video cho thấy nạn nhân được đặt nằm ngửa, kê cao chân.",
    ),
    QuizItem(
        key="leg-height",
        prompts=(
            "Khi sơ cứu người bị ngất, kê cao chân khoảng bao nhiêu?",
            "Theo video, chân nạn nhân ngất được kê cao khoảng bao nhiêu cm?",
        ),
        answers=("Khoảng 20–30 cm", "Chừng 20 đến 30 cm"),
        wrong=("Khoảng 2–3 cm", "Khoảng 5–10 cm", "Khoảng 50–60 cm", "Khoảng 1 mét", "Không cần kê cao"),
        explanation="Video hướng dẫn kê cao chân khoảng 20–30 cm.",
    ),
    QuizItem(
        key="why-raise-legs",
        prompts=(
            "Kê cao chân cho người bị ngất có tác dụng gì?",
            "Vì sao cần nâng chân người bị ngất lên cao?",
        ),
        answers=(
            "Giúp máu dồn về tim và não nhiều hơn",
            "Đưa thêm máu về tim và lên não",
        ),
        wrong=(
            "Giúp nạn nhân dễ nôn ra hơn",
            "Giúp hạ sốt cho nạn nhân nhanh",
            "Giúp giảm đau ở hai chân",
            "Giúp nạn nhân thở chậm lại",
            "Giúp tránh bị chuột rút chân",
        ),
        explanation="Video kê cao chân nạn nhân để máu dồn về tim và não, giúp nạn nhân mau tỉnh.",
    ),
    QuizItem(
        key="loosen-clothing",
        prompts=(
            "Với quần áo của người bị ngất, bạn nên làm gì?",
            "Theo video, cần xử lý quần áo nạn nhân ngất thế nào?",
        ),
        answers=(
            "Nới lỏng chỗ chật như cổ áo, thắt lưng",
            "Nới cổ áo, thắt lưng và chỗ quần áo bó chặt",
        ),
        wrong=(
            "Mặc thêm áo khoác thật dày",
            "Thắt chặt thắt lưng để giữ huyết áp",
            "Cài kín cúc cổ áo cho ấm",
            "Để nguyên, không được động vào",
            "Quấn chặt chăn quanh ngực nạn nhân",
        ),
        explanation="Video hướng dẫn nới lỏng quần áo chật như cổ áo, thắt lưng.",
    ),
    QuizItem(
        key="fresh-air",
        prompts=(
            "Nên giữ không gian quanh người bị ngất như thế nào?",
            "Theo video, môi trường xung quanh nạn nhân ngất cần ra sao?",
        ),
        answers=(
            "Thoáng khí, không để người xung quanh vây kín",
            "Giữ nơi thoáng, không cho đám đông bu kín",
        ),
        wrong=(
            "Đóng kín cửa và kéo hết rèm lại",
            "Gọi thật đông người tới đứng xem",
            "Đưa vào phòng kín và bật máy sưởi",
            "Cho nhiều người đứng sát xoa bóp",
            "Đốt nhiều nhang trong phòng cho ấm",
        ),
        explanation="Video nhắc giữ nơi thoáng khí, không để người xung quanh vây kín.",
    ),
    QuizItem(
        key="one-minute",
        prompts=(
            "Người bị ngất không tỉnh lại sau khoảng bao lâu thì cần gọi 115?",
            "Theo video, chờ khoảng bao lâu mà nạn nhân chưa tỉnh thì phải gọi 115?",
        ),
        answers=("Khoảng 1 phút", "Chừng một phút"),
        wrong=("Khoảng 10 giây", "Khoảng 15 phút", "Khoảng 30 phút", "Khoảng 1 giờ", "Đợi tới hôm sau"),
        explanation="Video hướng dẫn gọi 115 nếu nạn nhân không tỉnh lại sau khoảng 1 phút.",
    ),
    QuizItem(
        key="not-waking",
        prompts=(
            "Nạn nhân ngất không tỉnh lại sau khoảng 1 phút, bạn làm gì?",
            "Theo video, nếu người bị ngất mãi chưa tỉnh thì xử trí thế nào?",
        ),
        answers=("Gọi 115 và kiểm tra hơi thở", "Gọi 115, đồng thời kiểm tra nhịp thở"),
        wrong=(
            "Tạt nước lạnh vào mặt rồi chờ thêm",
            "Đổ nước đường vào miệng nạn nhân",
            "Để nằm yên thêm 30 phút rồi tính",
            "Lắc mạnh vai và tát vào mặt",
            "Xoa dầu gió rồi bế nạn nhân về nhà",
        ),
        explanation="Video hướng dẫn gọi 115 và kiểm tra hơi thở khi nạn nhân không tỉnh sau khoảng 1 phút.",
    ),
    QuizItem(
        key="not-breathing",
        prompts=(
            "Người bị ngất không thở bình thường, bạn cần làm gì?",
            "Theo video, khi kiểm tra thấy nạn nhân ngất không thở bình thường thì làm gì?",
        ),
        answers=("Bắt đầu CPR ngay", "Tiến hành hồi sinh tim phổi (CPR) ngay"),
        wrong=(
            "Kê cao chân thêm và tiếp tục chờ",
            "Cho ngửi dầu gió để kích thích",
            "Đỡ ngồi dậy cho dễ thở hơn",
            "Quạt mát và theo dõi thêm",
            "Cho uống nước ấm từng ngụm",
        ),
        explanation="Video nhấn mạnh: nạn nhân không thở bình thường thì bắt đầu CPR ngay.",
    ),
    QuizItem(
        key="food-drink",
        prompts=(
            "Khi nào mới được cho người bị ngất ăn hoặc uống?",
            "Theo video, cho nạn nhân ngất ăn uống vào thời điểm nào?",
        ),
        answers=("Chỉ khi nạn nhân đã tỉnh táo hoàn toàn", "Sau khi nạn nhân tỉnh táo hẳn"),
        wrong=(
            "Ngay khi vừa ngất để lấy lại sức",
            "Trong lúc nạn nhân còn mê man",
            "Ngay khi nạn nhân vừa hé mắt",
            "Trong lúc chờ nạn nhân tỉnh lại",
            "Bất cứ lúc nào nếu chỉ là nước lọc",
        ),
        explanation="Video dặn không cho ăn uống cho tới khi nạn nhân tỉnh táo hoàn toàn.",
    ),
)

LESSON_QUESTIONS: dict[str, tuple[QuizItem, ...]] = {
    "choking-conscious": _CHOKING_CONSCIOUS,
    "choking-self": _CHOKING_SELF,
    "infant-milk-aspiration": _INFANT_MILK_ASPIRATION,
    "rescue-breathing": _RESCUE_BREATHING,
    "bleeding-wounds": _BLEEDING_WOUNDS,
    "fainting": _FAINTING,
}
