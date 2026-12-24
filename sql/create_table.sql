# 数据库初始化
# @author <a href="https://github.com/eyeskeeper">冉森</a>


-- 用户表
create table if not exists user
(
    id             bigint auto_increment comment 'id' primary key,
    user_account   varchar(256)                           not null comment '账号',
    user_password  varchar(512)                           not null comment '密码',
    union_id       varchar(256)                           null comment '微信开放平台id',
    phone          varchar(20)                            default null comment '手机号',
    mp_open_id     varchar(256)                           null comment '公众号openid',
    user_name      varchar(256)                           null comment '用户昵称',
    user_avatar    varchar(1024)                          null comment '用户头像',
    user_profile   varchar(512)                           null comment '用户简介',
    user_role      varchar(256) default 'user'            not null comment '用户角色：user/admin/ban',
    current_streak int          default 0                 comment '全勤连击天数（当天全部进行中计划都完成才累计）',
    total_points   int          default 0                 comment '当前可用积分余额',
    miao_coins     bigint       default 1000             not null comment '喵币余额（商城货币，注册赠送1000；来源：打卡奖励/充值 1:1 兑换）',
    balance_cents  bigint       default 0                not null comment '现金余额（分）：Stripe 充值入账，死斗押金与奖励结算用（不可回兑）',
    nudge_text     varchar(20)                            default null comment '拍一拍模板文案（空则用系统默认）',
    create_time    datetime     default current_timestamp not null comment '创建时间',
    update_time    datetime     default current_timestamp not null on update current_timestamp comment '更新时间',
    is_delete      tinyint      default 0                 not null comment '是否删除',
    unique key uk_user_account (user_account),
    index idx_unionid (union_id),
    index idx_phone (phone),
    index idx_current_streak (current_streak)
) comment '用户' collate = utf8mb4_unicode_ci;

-- 2. 创建打卡记录表（按计划粒度打卡，三元组唯一键天然防重）
create table `check_in_record`
(
    record_id     bigint auto_increment comment '打卡记录id' primary key,
    user_id       bigint                             not null comment '关联用户id',
    plan_id       bigint                             not null comment '关联打卡计划id',
    check_in_date date                               not null comment '打卡日期（北京时间）',
    check_in_time datetime                           not null default current_timestamp comment '具体打卡时间点',
    status        tinyint                            not null default 0 comment '打卡状态 (0:正常, 1:补卡, 2:异常, 3:待审核)',
    remark        varchar(255)                       default null comment '打卡备注',
    unique key `uk_user_plan_date` (`user_id`, `plan_id`, `check_in_date`),
    index idx_plan_date (plan_id, check_in_date)
) comment='打卡记录表' collate = utf8mb4_unicode_ci;

-- 3. 打卡计划表（连击为计划级）
create table `check_in_plan`
(
    id              bigint       not null auto_increment comment '计划id' primary key,
    user_id         bigint       not null comment '用户id',
    plan_source     tinyint               default 0 not null comment '计划来源 (0:个人创建, 2:死斗挑战)',
    plan_mode       tinyint               default 0 not null comment '计划模式 (0:普通, 1:10分钟习惯，纯标记由前端实现计时)',
    duel_id         bigint                default null comment '关联死斗id（影子计划专属）',
    plan_name       varchar(128) not null comment '计划名称',
    plan_desc       varchar(512)          default null comment '计划描述',
    plan_type       tinyint               default 0 not null comment '计划类型 (0:学习, 1:运动, 2:阅读, 3:其他)',
    target_days     int                   default 0 comment '目标连续打卡天数',
    remind_time     varchar(5)            default null comment '提醒时间 (HH:mm，一期不推送，仅存储)',
    daily_tasks     json                  default null comment '每日任务列表 (JSON数组，AI 草稿/用户自定义)',
    current_streak  int                   default 0 not null comment '当前连续打卡天数（计划级）',
    max_streak      int                   default 0 not null comment '历史最长连续打卡天数（计划级）',
    total_tasks     int                   default 1 comment '总任务数',
    task_progress   varchar(512)          default '' comment '任务完成状态位图，第i位为1表示第i个任务已完成，如"00101"表示第1、3任务完成',
    completed_tasks int                   default 0 comment '已完成任务数（冗余字段，便于查询）',
    completion_time datetime              default null comment '全部完成时间',
    status          tinyint               default 0 not null comment '状态 (0:进行中, 1:已暂停, 2:已结束, 3:已完成)',
    create_time     datetime     default current_timestamp not null comment '创建时间',
    update_time     datetime     default current_timestamp not null on update current_timestamp comment '更新时间',
    is_delete       tinyint               default 0 not null comment '是否删除',
    index idx_user_id (user_id),
    index idx_plan_source (plan_source),
    index idx_duel_id (duel_id),
    index idx_status (status)
) comment='打卡计划表' collate = utf8mb4_unicode_ci;

-- 4. 猫精灵表（每计划一只猫，多猫方案）
create table `cat_spirit`
(
    id                  bigint       not null auto_increment comment '猫精灵id' primary key,
    plan_id             bigint       not null comment '关联计划id',
    cat_name            varchar(64)  not null comment '猫精灵名称',
    cat_avatar          varchar(1024)         default null comment '猫精灵头像/形象',
    cat_type            tinyint               default 0 not null comment '猫精灵类型 (0:勇士猫, 1:法师猫, 2:射手猫)',
    level               int                   default 1 not null comment '等级',
    experience          int                   default 0 not null comment '经验值',
    attack              int                   default 10 not null comment '攻击力',
    defense             int                   default 10 not null comment '防御力（一期展示属性，二期战斗消费）',
    max_hp              int                   default 100 not null comment '最大生命值（一期展示属性，二期战斗消费）',
    current_hp          int                   default 100 not null comment '当前生命值（一期展示属性，二期战斗消费）',
    boss_level          int                   default 1 not null comment '当前挑战的BOSS等级',
    boss_name           varchar(64)           default '' not null comment '当前BOSS名称（随机名库生成）',
    boss_hp             int                   default 100 not null comment '当前BOSS剩余血量（不自动回复）',
    boss_max_hp         int                   default 100 not null comment '当前BOSS最大血量',
    total_boss_defeated int                   default 0 not null comment '累计击败BOSS数量',
    create_time         datetime     default current_timestamp not null comment '创建时间',
    update_time         datetime     default current_timestamp not null on update current_timestamp comment '更新时间',
    unique key uk_plan_id (plan_id),
    index idx_level (level),
    index idx_boss_level (boss_level)
) comment='猫精灵表' collate = utf8mb4_unicode_ci;

-- 5. 喵币流水表（余额只随流水变动，balance_after 可重放对账）
create table `coin_transaction`
(
    id            bigint auto_increment comment '流水id' primary key,
    user_id       bigint                             not null comment '用户id',
    type          tinyint                            not null comment '类型 (0:注册赠送, 4:管理员调整, 7:打卡奖励, 10:现金余额兑换)',
    amount        bigint                             not null comment '变动数额（正收入/负支出）',
    balance_after bigint                             not null comment '变动后余额',
    biz_id        bigint                             default null comment '关联业务id（死斗id）',
    remark        varchar(255)                       default null comment '备注',
    create_time   datetime default current_timestamp not null comment '创建时间',
    index idx_user (user_id),
    index idx_biz (biz_id)
) comment='喵币流水表' collate = utf8mb4_unicode_ci;

-- 6. 习惯死斗挑战表
create table `duel`
(
    id                  bigint       not null auto_increment comment '死斗id' primary key,
    mode                tinyint               default 0 not null comment '玩法模式 (0:押金死斗, 1:组队打卡)',
    duel_name           varchar(128) not null comment '死斗名称',
    duel_desc           varchar(512)          default null comment '死斗描述',
    daily_tasks         json                  default null comment '每日任务清单（JSON 数组字符串，AI 草稿/组长自定义；空=无任务清单）',
    leader_id           bigint       not null comment '组长id（创建者）',
    join_mode           tinyint               default 0 not null comment '加入模式 (0:自由加入, 1:审批加入)',
    hidden              tinyint               default 0 not null comment '是否隐藏 (0:公开, 1:隐藏；隐藏局不在招募大厅出现，仅可通过组号/邀请海报发现)',
    deposit_per_member  bigint       not null comment '每人押金（分，押金死斗 100~5000 即 ¥1~¥50；组队打卡存 0）',
    total_days          int          not null comment '挑战天数（3~365）',
    start_date          date         not null comment '开始日期（北京时间，最早为明天）',
    end_date            date         not null comment '结束日期 = 开始日期 + total_days - 1',
    status              tinyint               default 0 not null comment '状态 (0:招募中, 1:进行中, 2:已结算, 3:已解散)',
    member_count        int                   default 1 not null comment '当前人数（冗余）',
    max_members         int                   default 50 not null comment '人数上限（2~50，创建时组长确定；存量局默认 50）',
    total_pool          bigint                default 0 not null comment '当前奖池总额（人数×押金，冗余）',
    removed_pool        bigint                default 0 not null comment '被移除成员罚没池（结算时按剩余成员天数占比分配）',
    settled             tinyint               default 0 not null comment '结算是否完成（幂等标记）',
    create_time         datetime     default current_timestamp not null comment '创建时间',
    update_time         datetime     default current_timestamp not null on update current_timestamp comment '更新时间',
    is_delete           tinyint               default 0 not null comment '是否删除',
    index idx_leader (leader_id),
    index idx_status (status),
    index idx_end_date (end_date)
) comment='习惯死斗挑战表' collate = utf8mb4_unicode_ci;

-- 7. 死斗成员表
create table `duel_member`
(
    id            bigint auto_increment comment '成员id' primary key,
    duel_id       bigint                             not null comment '死斗id',
    user_id       bigint                             not null comment '用户id',
    plan_id       bigint                             not null comment '影子计划id（复用打卡引擎）',
    deposit       bigint                             not null comment '本人押金（分，入局时快照）',
    refunded      bigint                             default 0 not null comment '累计已退金额（每日退还+移除退款）',
    checkin_days  int                                default 0 not null comment '已确认打卡天数（结算时重算）',
    status        tinyint                            default 0 not null comment '状态 (0:已加入, 1:进行中, 2:已结算, 3:已退出, 4:已移除)',
    join_time     datetime default current_timestamp not null comment '加入时间',
    unique key uk_duel_user (duel_id, user_id),
    index idx_user (user_id),
    index idx_plan (plan_id)
) comment='死斗成员表' collate = utf8mb4_unicode_ci;

-- 8. 打卡凭证与审核表（死斗专属）
create table `check_in_evidence`
(
    id             bigint auto_increment comment '凭证id' primary key,
    record_id      bigint                             not null comment '对应打卡记录id（唯一）',
    duel_id        bigint                             not null comment '死斗id',
    user_id        bigint                             not null comment '打卡用户id',
    image_path     varchar(1024)                      not null comment '凭证图片存储路径（相对）',
    image_preview_path varchar(1024)                  default null comment '预览图路径（服务端压缩小图，历史数据为空则回退原图）',
    review_status  tinyint                            default 0 not null comment '审核状态 (0:待审核, 1:通过, 2:驳回)',
    reviewer_id    bigint                             default null comment '审核人id（组长）',
    is_self_review tinyint                            default 0 not null comment '是否组长自审（公示标记）',
    ai_suggestion  tinyint                            default null comment 'AI建议 (空:未启用, 0:建议通过, 1:建议驳回)',
    ai_reason      varchar(512)                       default null comment 'AI 判断理由',
    review_remark  varchar(255)                       default null comment '审核备注（驳回必填）',
    review_time    datetime                           default null comment '审核时间',
    create_time    datetime default current_timestamp not null comment '创建时间',
    unique key uk_record (record_id),
    index idx_duel_status (duel_id, review_status)
) comment='打卡凭证与审核表' collate = utf8mb4_unicode_ci;

-- 9. 死斗加入申请表（审批加入模式）
create table `duel_join_request`
(
    id           bigint auto_increment comment '申请id' primary key,
    duel_id      bigint                             not null comment '死斗id',
    user_id      bigint                             not null comment '申请人id',
    inviter_id   bigint                             default null comment '邀请人id（扫码邀请走申请时留痕）',
    status       tinyint                            default 0 not null comment '状态 (0:待审核, 1:已通过, 2:已拒绝)',
    review_remark varchar(255)                      default null comment '审核备注（拒绝原因/喵币不足自动拒绝）',
    review_time  datetime                           default null comment '审核时间',
    create_time  datetime default current_timestamp not null comment '申请时间',
    index idx_duel_status (duel_id, status),
    index idx_user (user_id)
) comment='死斗加入申请表' collate = utf8mb4_unicode_ci;

-- 死斗弹劾表（组员弹劾组长投票）
create table `duel_impeachment`
(
    id           bigint auto_increment comment '弹劾id' primary key,
    duel_id      bigint                            not null comment '死斗id',
    initiator_id bigint                            not null comment '发起人id（成功后成为新组长）',
    reason       varchar(20)                       not null comment '弹劾原因（20字内）',
    status       tinyint default 0                 not null comment '状态 (0:进行中, 1:成功, 2:失败)',
    fail_reason  varchar(64)                       default null comment '失败原因（维持票过半/投票截止未过半/组长已变更/发起人已离局）',
    impeach_cnt  int     default 0                 not null comment '弹劾票数',
    maintain_cnt int     default 0                 not null comment '维持票数',
    expire_time  datetime                          not null comment '投票截止时间（发起+24小时）',
    finish_time  datetime                          default null comment '结束时间',
    create_time  datetime default current_timestamp not null comment '发起时间',
    index idx_duel_status (duel_id, status)
) comment='死斗弹劾表' collate = utf8mb4_unicode_ci;

-- 死斗弹劾投票表（一人一票，不可改票）
create table `duel_impeachment_vote`
(
    id             bigint auto_increment comment '投票id' primary key,
    impeachment_id bigint                             not null comment '弹劾id',
    duel_id        bigint                             not null comment '死斗id',
    user_id        bigint                             not null comment '投票人id',
    vote           tinyint                            not null comment '投票 (0:维持, 1:弹劾)',
    create_time    datetime default current_timestamp not null comment '投票时间',
    unique key uk_impeach_user (impeachment_id, user_id),
    index idx_duel (duel_id),
    index idx_user (user_id)
) comment='死斗弹劾投票表' collate = utf8mb4_unicode_ci;

-- 死斗邀请码表（每个成员每局一个固定码，海报复用）
create table `duel_invite`
(
    id         bigint auto_increment comment '邀请id' primary key,
    duel_id    bigint                             not null comment '死斗id',
    inviter_id bigint                             not null comment '邀请人id（成员/组长）',
    code       varchar(16)                        not null comment '邀请码（8位大写字母数字，剔除易混字符）',
    poster_url varchar(255)                       default null comment '邀请海报 URL（首次生成后回填复用）',
    create_time datetime default current_timestamp not null comment '创建时间',
    unique key uk_code (code),
    unique key uk_duel_inviter (duel_id, inviter_id),
    index idx_duel (duel_id)
) comment='死斗邀请码表' collate = utf8mb4_unicode_ci;

-- 用户通知表（通用通知，type 区分业务：1被移除出死斗，后续事件类型复用）
create table `user_notification`
(
    id          bigint auto_increment comment '通知id' primary key,
    user_id     bigint                             not null comment '接收人id',
    type        tinyint                            not null comment '通知类型 (1:被移除出死斗)',
    title       varchar(64)                        not null comment '标题',
    content     varchar(255)                       not null comment '正文',
    ref_id      bigint                             default null comment '关联业务id（如死斗id）',
    is_read     tinyint      default 0             not null comment '是否已读 (0:未读, 1:已读)',
    create_time datetime default current_timestamp not null comment '创建时间',
    index idx_user_read (user_id, is_read),
    index idx_user (user_id)
) comment='用户通知表' collate = utf8mb4_unicode_ci;

-- 死斗任务清单（2026-09-20 增补：组长创建时带入，成员影子计划复制）
alter table `duel` add column `daily_tasks` json default null comment '每日任务清单（JSON 数组字符串，AI 草稿/组长自定义；空=无任务清单）' after `duel_desc`;

-- 死斗组限制（2026-09-20 增补：组长规定人数上限 2~50、隐藏局不进招募大厅）
alter table `duel` add column `max_members` int not null default 50 comment '人数上限（2~50，创建时组长确定；存量局默认 50）' after `member_count`;
alter table `duel` add column `hidden` tinyint not null default 0 comment '是否隐藏 (0:公开, 1:隐藏；隐藏局不在招募大厅出现，仅可通过组号/邀请海报发现)' after `join_mode`;

-- 玩法模式（2026-09-20 增补：0 押金死斗 / 1 组队打卡（无押金无奖池，进行中可进出））
alter table `duel` add column `mode` tinyint not null default 0 comment '玩法模式 (0:押金死斗, 1:组队打卡)' after `id`;

-- 成就徽章表（2026-09-24 增补：code 定义于 AchievementConstant，一人一徽唯一）
create table `user_achievement`
(
    id          bigint auto_increment comment '记录id' primary key,
    user_id     bigint                             not null comment '用户id',
    code        varchar(32)                        not null comment '徽章编码（如 FIRST_CHECKIN/STREAK_7）',
    unlocked_at datetime default current_timestamp not null comment '解锁时间',
    unique key uk_user_code (user_id, code),
    index idx_user (user_id)
) comment='用户成就徽章表' collate = utf8mb4_unicode_ci;

-- 积分商城背包表（2026-09-24 增补：item_code 定义于 MallConstant）
create table `user_item`
(
    id          bigint auto_increment comment '记录id' primary key,
    user_id     bigint                             not null comment '用户id',
    item_code   varchar(32)                        not null comment '道具编码（如 MAKEUP_VOUCHER/DOUBLE_EXP）',
    quantity    int      default 0                 not null comment '持有数量',
    update_time datetime default current_timestamp not null on update current_timestamp comment '更新时间',
    unique key uk_user_item (user_id, item_code),
    index idx_user (user_id)
) comment='用户道具背包表' collate = utf8mb4_unicode_ci;

-- 好友关系表（2026-09-24 增补：申请-同意制；同意时写入双向两行）
create table `user_friend`
(
    id          bigint auto_increment comment '记录id' primary key,
    user_id     bigint                             not null comment '发起人id',
    friend_id   bigint                             not null comment '接受人id',
    status      tinyint default 0                  not null comment '状态 (0:待同意, 1:已同意)',
    agree_time  datetime                           default null comment '同意时间',
    create_time datetime default current_timestamp not null comment '申请时间',
    unique key uk_pair (user_id, friend_id),
    index idx_friend (friend_id, status)
) comment='好友关系表' collate = utf8mb4_unicode_ci;

-- 打卡点赞表（好友点赞打卡记录，被赞者得小鱼干）
create table `check_in_like`
(
    id          bigint auto_increment comment '点赞id' primary key,
    record_id   bigint                             not null comment '被赞打卡记录id',
    liker_id    bigint                             not null comment '点赞人id',
    target_id   bigint                             not null comment '记录主人id（冗余）',
    like_date   date                               not null comment '点赞日期（日限统计）',
    create_time datetime default current_timestamp not null comment '点赞时间',
    unique key uk_record_liker (record_id, liker_id),
    index idx_target_date (target_id, like_date)
) comment='打卡点赞表' collate = utf8mb4_unicode_ci;

-- 计划模板表（模板市场：官方/用户公开模板，一键套用建计划）
create table `plan_template`
(
    id            bigint       not null auto_increment comment '模板id' primary key,
    creator_id    bigint       not null comment '创建者id（admin 创建即官方模板）',
    template_name varchar(128) not null comment '模板名称',
    template_desc varchar(512)          default null comment '模板描述',
    plan_type     tinyint               default 0 not null comment '计划类型 (0:学习, 1:运动, 2:阅读, 3:其他)',
    target_days   int                   default 21 not null comment '目标连续打卡天数',
    daily_tasks   json                  default null comment '每日任务配置 (JSON数组)',
    total_tasks   int                   default 1 not null comment '总任务数',
    is_official   tinyint               default 0 not null comment '是否官方模板 (0:否, 1:是)',
    use_count     int                   default 0 not null comment '被套用次数',
    is_delete     tinyint               default 0 not null comment '是否删除',
    create_time   datetime     default current_timestamp not null comment '创建时间',
    update_time   datetime     default current_timestamp not null on update current_timestamp comment '更新时间',
    index idx_official (is_official),
    index idx_creator (creator_id)
) comment='计划模板表' collate = utf8mb4_unicode_ci;

-- 小鱼干（好友点赞获得，商城 1:1 兑积分）
alter table `user` add column `dried_fish` int not null default 0 comment '小鱼干（好友点赞获得，1:1 兑积分）' after `total_points`;

-- 系统公告表（2026-09-24 增补：admin 发布后广播复制到 user_notification）
create table `announcement`
(
    id         bigint auto_increment comment '公告id' primary key,
    title      varchar(64)                        not null comment '标题',
    content    varchar(512)                       not null comment '正文',
    creator_id bigint                             not null comment '发布人id（admin）',
    create_time datetime default current_timestamp not null comment '发布时间'
) comment='系统公告表' collate = utf8mb4_unicode_ci;

-- 用户黑名单表（2026-09-25 增补：拉黑=解除好友+封锁，静默不通知对方）
create table `user_block`
(
    id          bigint auto_increment comment '记录id' primary key,
    blocker_id  bigint                             not null comment '拉黑人id',
    blocked_id  bigint                             not null comment '被拉黑人id',
    create_time datetime default current_timestamp not null comment '拉黑时间',
    unique key uk_blocker_blocked (blocker_id, blocked_id),
    index idx_blocked (blocked_id)
) comment='用户黑名单表' collate = utf8mb4_unicode_ci;

-- 猫猫战斗系统重构（2026-09-25 增补：配额制 BOSS + 组队共享 BOSS + 随机事件）
alter table `duel` add column `boss_level` int not null default 1 comment '共享BOSS等级' after `max_members`;
alter table `duel` add column `boss_name` varchar(64) default null comment '共享BOSS名' after `boss_level`;
alter table `duel` add column `boss_hp` int default null comment '共享BOSS当前血量' after `boss_name`;
alter table `duel` add column `boss_max_hp` int default null comment '共享BOSS最大血量' after `boss_hp`;
alter table `duel` add column `boss_killed` int not null default 0 comment '本局已击杀共享BOSS数' after `boss_max_hp`;
alter table `duel` add column `boss_quota` int not null default 3 comment '共享BOSS配额（ceil(totalDays/7)）' after `boss_killed`;
alter table `check_in_plan` add column `boss_killed` int not null default 0 comment '本计划已击杀BOSS数（个人局配额追踪）' after `current_streak`;
alter table `check_in_plan` add column `boss_quota` int not null default 1 comment '本计划BOSS配额（ceil(targetDays/7)）' after `boss_killed`;

-- 审核改版（2026-11-08 增补：审核方式可选组长审核/组内互审，AI 预审按局开关；互审派单按修正版错位环算定落库）
alter table `duel` add column `review_mode` tinyint not null default 0 comment '审核方式 (0:组长审核, 1:组内互审)' after `join_mode`;
alter table `duel` add column `ai_review` tinyint not null default 0 comment 'AI 预审 (0:关闭, 1:开启；AI建议通过直接免人工，建议驳回转人工)' after `review_mode`;
alter table `check_in_evidence` add column `assignee_id` bigint default null comment '互审派单审核员id（提交时按错位环算定；组长审核模式为空）' after `reviewer_id`;

-- 审核上诉与举报（2026-11-09 增补：互审局驳回48h内可上诉组长仲裁，超时自动改判；组长局驳回直接举报，互审局上诉维持后可举报；admin 可改判未结算局）
create table `evidence_appeal`
(
    id            bigint auto_increment comment '上诉id' primary key,
    evidence_id   bigint       not null comment '凭证id（每凭证限一条上诉）',
    duel_id       bigint       not null comment '死斗id',
    appealer_id   bigint       not null comment '上诉人（凭证提交者本人）',
    reason        varchar(255) not null comment '上诉理由',
    status        tinyint               default 0 not null comment '状态 (0:待组长仲裁, 1:改判通过, 2:维持驳回, 3:超时自动改判通过)',
    handler_id    bigint                default null comment '处理人（组长/admin；超时自动改判为空）',
    handle_remark varchar(255)          default null comment '处理备注',
    handle_time   datetime              default null comment '处理时间',
    create_time   datetime     default current_timestamp not null comment '提交时间',
    unique key uk_evidence (evidence_id),
    index idx_duel_status (duel_id, status)
) comment='凭证上诉表（互审局专属救济通道）' collate = utf8mb4_unicode_ci;

create table `duel_report`
(
    id            bigint auto_increment comment '举报id' primary key,
    duel_id       bigint       not null comment '被举报死斗id',
    reporter_id   bigint       not null comment '举报人',
    evidence_id   bigint       not null comment '关联凭证id',
    reason        varchar(255) not null comment '举报理由',
    status        tinyint               default 0 not null comment '状态 (0:待处理, 1:改判通过, 2:维持原判, 3:无法处理（局已结算/成员已离局）)',
    admin_id      bigint                default null comment '处理admin',
    handle_remark varchar(255)          default null comment '处理备注（含误判留痕：原审核人及连带组长）',
    handle_time   datetime              default null comment '处理时间',
    create_time   datetime     default current_timestamp not null comment '举报时间',
    unique key uk_duel_reporter (duel_id, reporter_id),
    index idx_status (status)
) comment='死斗举报表（组长局驳回直报；互审局上诉维持后可报；每人每局限一次）' collate = utf8mb4_unicode_ci;

-- 审核运营补强（2026-11-09 增补二：派单通知/解散转个人/罚没退还/误判标记与计数）
alter table `duel_member` add column `confiscated` bigint not null default 0 comment '被移除时累计罚没额（解散时按额退还本人，退不完沉没）' after `refunded`;
alter table `check_in_evidence` add column `overturned` tinyint not null default 0 comment '是否已被上诉/举报改判（误判计数=同局该原审核人 overturned 凭证数）' after `assignee_id`;

-- 死斗每日缺卡分成（2026-11-10 增补：次日打卡即领昨日缺卡池均分；审核SLA当日化；改判组长扣回；最后一天池结算时发放）
alter table `duel` add column `daily_shared_out` bigint not null default 0 comment '每日缺卡分成已发总额（结算池扣减防超发；改判扣回时等额回冲）' after `removed_pool`;

-- 双币制账本（2026-12-16 增补：balance_cents 现金余额走 Stripe 充值；billing_record 为分账本）
-- 充值记录表
create table if not exists `recharge_record`
(
    id             bigint       not null comment '记录id' primary key,
    user_id        bigint                                not null comment '用户id',
    amount         bigint                                not null comment '充值金额（分）',
    payment_method varchar(32)                            not null comment '支付方式：stripe/alipay/wechat',
    payment_id     varchar(256)                           default null comment '第三方支付ID',
    status         varchar(32)  default 'pending'         not null comment '状态：pending/success/failed/refunded',
    description    varchar(255)                           default null comment '充值说明',
    create_time    datetime     default current_timestamp not null comment '创建时间',
    update_time    datetime     default current_timestamp not null on update current_timestamp comment '更新时间',
    index idx_user (user_id),
    index idx_payment_id (payment_id)
) comment '充值记录表' collate = utf8mb4_unicode_ci;

-- 消费账单表（balance_cents 余额只随账单变动，balance_after 可重放对账）
create table if not exists `billing_record`
(
    id             bigint       not null comment '账单id' primary key,
    user_id        bigint                                not null comment '用户id',
    request_log_id bigint                                default null comment '关联的请求日志ID',
    biz_id         bigint                                default null comment '关联业务id（死斗id；充值/兑换为空）',
    amount         bigint                                not null comment '消费金额（分）',
    balance_before bigint                                not null comment '消费前余额（分）',
    balance_after  bigint                                not null comment '消费后余额（分）',
    description    varchar(512)                           default null comment '消费说明',
    billing_type   varchar(32)                            not null comment '账单类型：api_call/recharge/refund',
    create_time    datetime     default current_timestamp not null comment '创建时间',
    index idx_user (user_id),
    index idx_billing_type (billing_type),
    index idx_biz (biz_id)
) comment '消费账单表' collate = utf8mb4_unicode_ci;

-- 存量库迁移（2026-12-16 双币制：金额列 int→bigint 防溢出；user 加 balance_cents）
-- 新库直接跑上面的建表语句即可，以下仅对已存在的旧测试库执行一遍
alter table `user` modify column `miao_coins` bigint default 1000 not null comment '喵币余额（商城货币，注册赠送1000；来源：打卡奖励/充值 1:1 兑换）';
alter table `user` add column `balance_cents` bigint default 0 not null comment '现金余额（分）：Stripe 充值入账，死斗押金与奖励结算用（不可回兑）' after `miao_coins`;
alter table `coin_transaction` modify column `amount` bigint not null comment '变动数额（正收入/负支出）';
alter table `coin_transaction` modify column `balance_after` bigint not null comment '变动后余额';
alter table `duel` modify column `deposit_per_member` bigint not null comment '每人押金（喵币，押金死斗 100~5000；组队打卡存 0）';
alter table `duel` modify column `total_pool` bigint default 0 not null comment '当前奖池总额（人数×押金，冗余）';
alter table `duel` modify column `removed_pool` bigint default 0 not null comment '被移除成员罚没池（结算时按剩余成员天数占比分配）';
alter table `duel` modify column `daily_shared_out` bigint default 0 not null comment '每日缺卡分成已发总额（结算池扣减防超发；改判扣回时等额回冲）';
alter table `duel_member` modify column `deposit` bigint not null comment '本人押金（分，入局时快照）';
alter table `duel_member` modify column `refunded` bigint default 0 not null comment '累计已退金额（每日退还+移除退款）';
alter table `duel_member` modify column `confiscated` bigint default 0 not null comment '被移除时累计罚没额（解散时按额退还本人，退不完沉没）';
alter table `billing_record` add column `biz_id` bigint default null comment '关联业务id（死斗id；充值/兑换为空）' after `request_log_id`;
alter table `billing_record` add index `idx_biz` (biz_id);
