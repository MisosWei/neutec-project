-- 範例文章（已有文章時略過）
CREATE TEMPORARY TABLE seed_articles ON COMMIT DROP AS
SELECT u.id AS author_id, now() - make_interval(days => s.days_ago, mins => s.days_ago * 37) AS created_at,
       s.status, s.title, s.content, string_to_array(s.tags, ',') AS tags
FROM (VALUES
    (1, 'user1@example.com', 'PUBLISHED', '在家手沖咖啡的第一步', '咖啡,生活',
     '新手不用急著買齊器材，一支濾杯、一個手沖壺和新鮮的咖啡豆就能開始。先固定水溫和粉量，再慢慢調整研磨粗細，最容易喝出差別。'),
    (2, 'user1@example.com', 'DRAFT', '週末花蓮兩天一夜行程', '旅行,花蓮',
     '第一天走海岸線看海，傍晚逛夜市；第二天早起到山區散步，中午吃完扁食再搭車回家。交通班次還需要確認。'),
    (3, 'user2@example.com', 'PUBLISHED', '養成閱讀習慣的五個小方法', '閱讀,習慣',
     '把書放在隨手拿得到的地方，每天只讀十頁，睡前半小時放下手機。目標設得小一點，反而比較容易持續。'),
    (4, 'user2@example.com', 'PUBLISHED', '陽台種香草植物的心得', '園藝,生活',
     '薄荷和迷迭香很好照顧，羅勒則需要充足的陽光。土壤表面乾了再澆水，大多數失敗都是因為澆太多。'),
    (5, 'user1@example.com', 'DRAFT', '淺焙與深焙咖啡豆怎麼選', '咖啡',
     '喜歡果香和明亮的酸味可以選淺焙，喜歡巧克力、堅果風味則適合深焙。還想補充中焙的介紹。'),
    (6, 'user1@example.com', 'PUBLISHED', '10% 的進步比想像中重要', '習慣,自我成長',
     '每次只比上次好一點點，累積起來就很可觀。與其訂下遠大的目標，不如先找一件今天就能完成的小事。'),
    (7, 'user2@example.com', 'DRAFT', '第一次爬百岳的裝備清單', '登山,旅行',
     '合腳的登山鞋、雨衣、頭燈和保暖衣物是基本配備。行動糧和急救用品的份量還在整理。'),
    (8, 'user2@example.com', 'PUBLISHED', '三十分鐘完成的家常晚餐', '料理,生活',
     '先煮飯，再處理蔬菜，最後炒肉。把食材前一晚切好放冰箱，下班後也能輕鬆開伙。'),
    (9, 'user1@example.com', 'PUBLISHED', '城市散步：尋找老街裡的咖啡館', '咖啡,旅行',
     '避開假日人潮，平日上午最適合慢慢走。挑一間靠窗的位置，看街上的人來來往往，就是很好的休息。'),
    (10, 'user2@example.com', 'PUBLISHED', '新手慢跑的常見迷思', '運動,健康',
     '不需要一開始就跑得快，能一邊跑一邊說話的速度剛剛好。比起距離，先養成固定出門的習慣更重要。'),
    (11, 'user1@example.com', 'PUBLISHED', '手機攝影的構圖技巧', '攝影',
     '打開格線，把主體放在交叉點上；靠近一點，讓畫面更單純。清晨和傍晚的光線最柔和，適合練習。'),
    (12, 'user2@example.com', 'DRAFT', '整理房間的斷捨離筆記', '生活,習慣',
     '先從抽屜開始，把一年沒用過的東西放進箱子。三個月後都沒打開，就可以考慮送人。'),
    (13, 'user1@example.com', 'PUBLISHED', '黑膠唱片入門指南', '音樂',
     '入門唱盤不必追求昂貴，唱針和擺放位置更影響聲音。二手唱片行是挖寶的好地方，記得先檢查刮痕。'),
    (14, 'user2@example.com', 'PUBLISHED', '改善睡眠品質的睡前習慣', '健康,習慣',
     '固定起床時間比固定睡覺時間更有效。午後減少咖啡因，睡前把燈光調暗，身體會慢慢記住節奏。'),
    (15, 'user1@example.com', 'DRAFT', '自製燕麥餅乾食譜', '料理,烘焙',
     '燕麥、香蕉和堅果混合後壓平，烤到邊緣金黃即可。甜度和烘烤時間還要再試幾次。')
) AS s (days_ago, email, status, title, tags, content)
JOIN users u ON lower(u.email) = s.email AND u.is_deleted = false
WHERE NOT EXISTS (SELECT 1 FROM articles);

INSERT INTO tags (name, create_user, update_user)
SELECT DISTINCT ON (lower(tag)) tag, 0, 0
FROM seed_articles, unnest(tags) AS tag
ORDER BY lower(tag), tag
ON CONFLICT (lower(name)) DO NOTHING;

INSERT INTO articles (title, content, status, author_id, create_user, create_datetime, update_user, update_datetime)
SELECT title, content, status, author_id, author_id, created_at, author_id, created_at
FROM seed_articles
ORDER BY created_at;

INSERT INTO article_tags (article_id, tag_id)
SELECT a.id, t.id
FROM seed_articles s
JOIN articles a ON a.title = s.title AND a.author_id = s.author_id
CROSS JOIN unnest(s.tags) AS tag
JOIN tags t ON lower(t.name) = lower(tag);
