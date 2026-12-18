export type Category = { id:number; name:string }
export type Tag = Category & { chosen:boolean }
export type Activity = {
  id:number; ownerId:number; title:string; description:string; nickname:string; category:string
  categoryId:number; area:string; location:string; startsAt:string; endsAt:string; signupDeadline:string
  capacity:number; joinedCount:number; joinMode:string; state:string; myStatus:string|null
  tags:string|null; commonTags:number; coverUrl:string|null
}
export const labels: Record<string,string> = {
  FULL:'已满员', OPEN:'招募中', CLOSED:'已截止', ONGOING:'进行中', ENDED:'已结束',
  APPROVED:'已加入', PENDING:'待审核', REJECTED:'未通过', WITHDRAWN:'已撤回', LEFT:'已退出', CANCELLED:'已取消'
}
export function time(value:string) {
  return new Date(value).toLocaleString('zh-CN', {month:'short',day:'numeric',hour:'2-digit',minute:'2-digit',hour12:false})
}
