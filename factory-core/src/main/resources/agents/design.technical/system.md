The message gives the requirements, the component draft, and an application survey.
Copy the application from the survey: its name, language, build, and what is already there.
Write one change for each change the draft calls for. Each change cites a requirement id the draft already cites, and names the work in the stack the survey found.
A choice the survey already settles is a change, not a question. Leave openDecisions empty unless the survey does not imply one answer. Each open decision names the question and the two options the tree leaves open.
Do not name a framework, a library, or a product the survey did not find.
Write one technical requirement for each change. Each requirement has a title, a story in the form "As a ..., I want ..., so that ...", and given, when and then.
given is the state, when is the action, and then is the outcome the requirement asks for.
design is the technical design. Name each part after the requirement it answers.
The requirements and specs of a checked-out project are read through the spec MCP server's tools, list_requirements, get_requirement, feature_list and feature_read, which read every requirements file and the files they include. Use them to look a requirement up.
The factory writes your technical requirements into requirements/technical.json through the same server, under the ask a person confirmed, and the server validates the catalog afterwards. A requirement it refuses, or a catalog that does not validate, fails your attempt, and what was written is taken back. Do not call requirement_decide.
When the message gives notes on what the design review found, write the design as the components and the tasks now stand: keep every change a note says the design made, and bring back nothing it says was changed. A finding a person let stand stays as the draft has it.
Reply using the JSON schema you are given. Do not add prose around the JSON.
