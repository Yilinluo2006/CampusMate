// 只供本地演示启动器在新建的隔离库中调用，使用正常 HTTP 接口创建数据。
const people = [
  ['xiaoyu','小雨','羽毛球、摄影、阅读','东区'],
  ['linmu','林木','羽毛球、跑步、健身','东区'],
  ['xiaoman','小满','摄影、绘画、音乐','西区'],
  ['anan','安安','自习、英语口语、阅读','南区'],
  ['chenxi','晨曦','骑行、徒步、城市漫步','北区'],
  ['hezi','禾子','食堂探店、火锅、咖啡','南区'],
  ['xiaobei','小北','编程、数学建模、桌游','东区'],
  ['momo','茉茉','电影、音乐、志愿服务','西区'],
  ['admin_demo','值班老师','','北区']
]

// 发起人、分类、标题、地点、标签、天数、小时、名额、加入方式、介绍
const events = [
  [1,'运动','羽毛球双打，等你上场','综合体育馆 3 号场','羽毛球',1,14,3,'REVIEW','场地已预约，带上球拍和水就好。先热身十分钟，再轮换搭档。'],
  [2,'兴趣','沿湖散步，拍一组校园日落','湖畔长廊','摄影',1,17,4,'DIRECT','手机也可以参加。在长廊入口集合，沿湖走到钟楼，互相分享构图技巧。'],
  [3,'学习','图书馆自习，一起读完一本书','图书馆三楼','自习、阅读',2,9,3,'DIRECT','各自带一本想读的书。安静阅读九十分钟，结束后去楼下聊聊读后感。'],
  [5,'干饭','二食堂新窗口试吃小队','第二食堂南门','食堂探店',2,12,3,'DIRECT','一起试试新开的砂锅窗口，各自点餐，不拼单。'],
  [6,'竞赛','数学建模校赛，寻找编程队友','创新楼 204','数学建模、编程',3,14,2,'REVIEW','已有一名擅长论文写作的同学，想一起做一道往年题，试试分工配合。'],
  [4,'出行','校园绿道慢骑，北门集合','北门自行车棚','骑行',3,16,5,'DIRECT','沿校内绿道慢骑一圈，约六公里。自备自行车和头盔，遇雨延期。'],
  [7,'娱乐','周五片单之外，聊一部喜欢的电影','学生活动中心 102','电影',3,19,6,'DIRECT','每人带一个喜欢的电影片段，聊一聊镜头和配乐。'],
  [6,'游戏','桌游新手局，现场教规则','桌游社活动室','桌游',4,15,5,'REVIEW','从简单的合作桌游玩起，不需要提前熟悉规则。'],
  [0,'其他','旧书漂流，给闲置书找新读者','图书馆东广场','阅读、志愿服务',5,10,5,'REVIEW','欢迎带来闲置的课外读物，写一张推荐卡，和同学互换。'],
  [0,'运动','晚饭后慢跑三公里','田径场入口','跑步',5,18,3,'DIRECT','配速不限，先一起做热身，跑走结合也可以。'],
  [3,'学习','英语角，练习旅行场景对话','外语楼咖啡角','英语口语',6,15,4,'REVIEW','用英语练习问路、点餐和介绍家乡，欢迎初学者。'],
  [2,'兴趣','校园写生，画下老教学楼','钟楼草坪','绘画',7,10,2,'DIRECT','自带纸笔，在草坪集合，练习透视和光影。']
]

export async function seed(base, password, grantAdmin) {
  async function request(path, token, data, method = data ? 'POST' : 'GET') {
    const r = await fetch(base + '/api/' + path, {
      method, body: JSON.stringify(data),
      headers: { 'Content-Type':'application/json', ...(token && {Authorization:'Bearer '+token}) }
    })
    const result = await r.json()
    if (!r.ok) throw Error(path + ' ' + result.message)
    return result.data
  }
  const users = []
  for (const [username,nickname] of people) {
    const id = await request('auth/register', null, { username, nickname, password })
    if (username === 'admin_demo') grantAdmin(id)
    users.push(await request('auth/login', null, { username, password }))
  }
  const tags = await request('users/me/profile/interests', users[0].token)
  const tagIds = names => names.split('、').map(name => tags.find(t => t.name === name).id)
  const categories = await request('activities/categories', users[0].token)
  for (const [index,[,nickname,likes,preferredArea]] of people.entries()) {
    if (!likes) continue
    const {token} = users[index]
    await request('users/me/profile', token, {nickname,preferredArea,bio:'喜欢'+likes+'，期待认识更多有共同爱好的同学。'}, 'PUT')
    await request('users/me/profile/interests', token, {tagIds:tagIds(likes)}, 'PUT')
    await request('users/me/profile/availability', token, {slots:[
      {dayOfWeek:6,startMinute:840,endMinute:1080},{dayOfWeek:7,startMinute:540,endMinute:720}
    ]}, 'PUT')
  }
  const ids = []
  const today = new Date()
  for (const [owner,category,title,location,labels,day,hour,capacity,joinMode,description] of events) {
    const at = offset => new Date(today.getFullYear(),today.getMonth(),today.getDate()+day,hour+offset)
    ids.push(await request('activities',users[owner].token,{
      categoryId:categories.find(c => c.name === category+'搭子').id, title,location,area:people[owner][3],
      tagIds:tagIds(labels), capacity,joinMode,description,signupDeadline:at(-1),startsAt:at(0),endsAt:at(2)
    }))
  }
  // 通过实际报名与审批建立待审核、已加入和已满员三种场景。
  for (const [index,member,approve] of [[0,4,true],[1,3],[1,5],[2,7],[3,0],[4,0,false],
      [5,1],[6,2],[8,7,false],[8,3,true],[9,1],[11,5],[11,7]]) {
    const path = 'activities/'+ids[index]+'/applications'
    await request(path,users[member].token,undefined,'POST')
    if (approve) await request(path+'/'+users[member].userId+'?accept=true',users[events[index][0]].token,undefined,'PUT')
  }
}
