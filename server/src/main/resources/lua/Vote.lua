-- vote.lua
-- KEYS[1] : vote:user hash key（记录用户投票）
-- KEYS[2] : vote:counter:true 支持票计数器
-- KEYS[3] : vote:counter:false 反对票计数器
-- ARGV[1] : userId
-- ARGV[2] : 投票值 "true" / "false"

-- 判断用户是否已经投过票
local hasVoted = redis.call('HEXISTS', KEYS[1], ARGV[1])
if hasVoted == 1 then
    -- 已投票，返回0代表失败
    return 0
end
-- 写入用户投票记录
redis.call('HSET', KEYS[1], ARGV[1], ARGV[2])
-- 对应计数器+1
if ARGV[2] == 'true' then
    redis.call('INCR', KEYS[2])
else
    redis.call('INCR', KEYS[3])
end
-- 投票成功返回1
return 1
