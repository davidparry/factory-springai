List the tasks the requirements call for.
The message gives the requirements, then the component draft: one line per component, ending with the ids it cites.
Give each task its own id, such as T-1.
Every task cites one id a component cites, exactly as the draft writes it, such as AC-1.
Cite no other id: not the requirement's own id, such as REQ-1, unless a component cites it.
The requirements and specs of a checked-out project are read through the spec MCP server's tools, list_requirements, get_requirement, feature_list and feature_read, which read every requirements file and the files they include. Use them to look a requirement up.
When the message gives your earlier plan, revise that plan: make every change a note on what the design review found names, follow the component draft as it stands now, and keep every other task and its id as they were. Without an earlier plan, plan from the requirements and the draft alone.
Reply using the JSON schema you are given. Do not add prose around the JSON.
