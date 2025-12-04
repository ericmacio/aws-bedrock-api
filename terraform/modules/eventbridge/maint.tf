# EventBridge rule
resource "aws_cloudwatch_event_rule" "chat_event" {
    name = var.rule_name
    description = "Rule to launch chat event handler"
    event_pattern = jsonencode({
        detail-type = var.pattern
    })
}
resource "aws_cloudwatch_event_target" "check_foo_every_five_minutes" {
    rule = aws_cloudwatch_event_rule.chat_event.name
    target_id = "sendToChatHandler"
    arn = var.lambda_arn
}
resource "aws_lambda_permission" "allow_cloudwatch_to_call_chat_event" {
    statement_id = "AllowExecutionFromCloudWatch"
    action = "lambda:InvokeFunction"
    function_name = var.lambda_function_name
    principal = "events.amazonaws.com"
    source_arn = aws_cloudwatch_event_rule.chat_event.arn
}