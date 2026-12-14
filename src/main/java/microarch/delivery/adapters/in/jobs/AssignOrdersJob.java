package microarch.delivery.adapters.in.jobs;

import lombok.extern.slf4j.Slf4j;
import microarch.delivery.core.application.commands.AssignOrderCommand;
import microarch.delivery.core.application.commands.AssignOrderCommandHandler;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobExecutionContext;

@Slf4j
@DisallowConcurrentExecution
public class AssignOrdersJob implements Job {
    private final AssignOrderCommandHandler assignOrdersCommandHandler;

    public AssignOrdersJob(AssignOrderCommandHandler assignOrdersCommandHandler) {
        this.assignOrdersCommandHandler = assignOrdersCommandHandler;
    }

    @Override
    public void execute(JobExecutionContext context) {
        var result = assignOrdersCommandHandler.handle(AssignOrderCommand.create().getValueOrThrow());
        if (result.isSuccess()) {
            return;
        }

        var error = result.getError();
        switch (error.getCode()) {
            case "dispatch.courier.not.found" ->
                    log.debug("Назначение заказа не выполнено: {} ({})", error.getMessage(), error.getCode());
            default ->
                    log.warn("Ошибка назначения заказа: {} ({})", error.getMessage(), error.getCode());
        }
    }
}
