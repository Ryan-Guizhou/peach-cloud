import { tr } from '../../composables/translations'
import type { JobAction, JobState, SchedulerJobSave } from '../../types/scheduler'

export const jobStates: Record<JobState, string> = {
  get DRAFT() { return tr('ui.scheduler.draft') },
  get ENABLED() { return tr('common.enable') },
  get PAUSED() { return tr('ui.scheduler.paused') },
  get DISABLED() { return tr('ui.scheduler.disabled') },
  get DELETED() { return tr('ui.scheduler.deleted') },
}
export const executionStates: Record<string, string> = {
  get CREATED() { return tr('ui.scheduler.pending.dispatch') },
  get QUEUED() { return tr('ui.scheduler.queued') },
  get RUNNING() { return tr('ui.scheduler.running') },
  get RETRY_WAIT() { return tr('ui.scheduler.waiting.to.retry') },
  get SUCCEEDED() { return tr('ui.scheduler.success') },
  get FAILED() { return tr('ui.scheduler.failed') },
  get TIMED_OUT() { return tr('ui.scheduler.timed.out') },
  get CANCELLED() { return tr('ui.scheduler.cancelled') },
  get SKIPPED() { return tr('ui.scheduler.skipped') },
  get DEAD() { return tr('ui.scheduler.retries.exhausted') },
}
export const actionLabels: Record<JobAction, string> = {
  get enable() { return tr('common.enable') },
  get pause() { return tr('ui.scheduler.pause') },
  get resume() { return tr('ui.scheduler.resume') },
  get disable() { return tr('ui.scheduler.disabled') },
  get delete() { return tr('ui.shell.delete') },
  get run() { return tr('ui.scheduler.run.now') },
}
export const scheduleLabels = {
  get CRON() { return tr('ui.scheduler.cron.expression') },
  get FIXED_INTERVAL() { return tr('ui.scheduler.fixed.interval') },
  get ONE_TIME() { return tr('ui.scheduler.once') },
}
export const options = (labels: Record<string, string>) => Object.entries(labels).map(([value, label]) => ({ value, label }))
export const displayTime = (value?: string) => value ? value.replace('T', ' ') : '—'
export const errorText = (error: unknown) => error instanceof Error ? error.message : tr('ui.scheduler.operation.failed.try.again')
export function canAct(state: JobState, action: JobAction): boolean {
  const allowed: Record<JobAction, JobState[]> = {
    enable: ['DRAFT', 'DISABLED'], pause: ['ENABLED'], resume: ['PAUSED'],
    disable: ['ENABLED', 'PAUSED'], delete: ['DRAFT', 'DISABLED'], run: ['DRAFT', 'ENABLED', 'PAUSED', 'DISABLED'],
  }
  return allowed[action].includes(state)
}
export function defaultJob(): SchedulerJobSave {
  return { jobCode: '', jobName: '', applicationName: '', handlerName: '', scheduleType: 'CRON', cronExpression: '0 0/5 * * * ?', timeZone: 'Asia/Shanghai', misfirePolicy: 'FIRE_ONCE_NOW', concurrencyPolicy: 'DISALLOW', timeoutMs: 1800000, maxAttempts: 1, retryIntervalSeconds: 60, parametersJson: '{}' }
}
