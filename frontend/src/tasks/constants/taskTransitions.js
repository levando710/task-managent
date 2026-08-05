import { TaskStatus } from './taskStatus'

export const TaskStatusTransitions = Object.freeze({
  [TaskStatus.TODO]: [TaskStatus.IN_PROGRESS],
  [TaskStatus.IN_PROGRESS]: [TaskStatus.TODO, TaskStatus.DONE],
  [TaskStatus.DONE]: [TaskStatus.IN_PROGRESS],
})

export const TaskTransitionLabel = Object.freeze({
  [TaskStatus.TODO]: {
    [TaskStatus.IN_PROGRESS]: 'Start work',
  },
  [TaskStatus.IN_PROGRESS]: {
    [TaskStatus.TODO]: 'Move back to do',
    [TaskStatus.DONE]: 'Mark done',
  },
  [TaskStatus.DONE]: {
    [TaskStatus.IN_PROGRESS]: 'Reopen task',
  },
})
